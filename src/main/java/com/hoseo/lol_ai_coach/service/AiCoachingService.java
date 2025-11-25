package com.hoseo.lol_ai_coach.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hoseo.lol_ai_coach.util.ChampionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiCoachingService {

    private final ObjectMapper objectMapper;
    private final ChampionUtil championUtil;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    // 사용자님 목록에 확실히 존재하는 'gemini-2.0-flash' 모델 사용
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent";

    public String generateCoaching(Integer myChampionId, Integer enemyChampionId,
                                   double winRate, int totalGames,
                                   double avgKills, double avgDeaths, double avgAssists,
                                   String myPosition) {

        // 1. 키 체크 및 공백 제거 (실수 방지)
        if (geminiApiKey == null || geminiApiKey.trim().length() < 10) {
            return "❌ API 키가 설정되지 않았습니다. application.properties를 확인하세요.";
        }
        // 혹시 모를 공백 제거
        String cleanApiKey = geminiApiKey.trim();

        try {
            String myName = championUtil.getChampionName(myChampionId);
            String enemyName = championUtil.getChampionName(enemyChampionId);
            String normalizedPosition = normalizePosition(myPosition);
            String positionSentence = buildPositionSentence(normalizedPosition, myName, enemyName);

            // 2. 프롬프트 생성
            String promptText;
            if (totalGames == 0) {
                promptText = String.format(
                        "롤(LoL) 전략 가이드.\n" +
                                "%s\n" +
                                "통계 데이터가 부족함. 너의 지식을 바탕으로 다음을 한국어로 3줄 요약해줘:\n" +
                                "1. 라인전 팁\n" +
                                "2. 추천 아이템\n" +
                                "3. 주의할 점",
                        positionSentence
                );
            } else {
                promptText = String.format(
                        "롤(LoL) 전략 분석.\n" +
                                "%s\n" +
                                "데이터: 승률 %.1f%% (표본 %d게임)\n" +
                                "위 데이터를 참고하여 다음을 한국어로 3줄 요약해줘:\n" +
                                "1. 승률 기반 분석\n" +
                                "2. 아이템 빌드\n" +
                                "3. 운영 팁",
                        positionSentence, winRate, totalGames
                );
            }

            // 3. JSON 본문 생성 (Jackson 사용 - 구조 엄격 준수)
            // { "contents": [ { "parts": [ { "text": "..." } ] } ] }
            ObjectNode rootNode = objectMapper.createObjectNode();
            ArrayNode contentsArray = rootNode.putArray("contents");
            ObjectNode contentNode = contentsArray.addObject();
            ArrayNode partsArray = contentNode.putArray("parts");
            ObjectNode partNode = partsArray.addObject();
            partNode.put("text", promptText);

            String jsonInputString = objectMapper.writeValueAsString(rootNode);

            // 4. HTTP 요청 보내기
            URL url = new URL(GEMINI_API_URL + "?key=" + cleanApiKey);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);
            con.setConnectTimeout(10000);
            con.setReadTimeout(10000);

            try (OutputStream os = con.getOutputStream()) {
                byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 5. 응답 받기
            int responseCode = con.getResponseCode();

            if (responseCode == 200) {
                // 성공 시
                BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }

                JsonNode responseRoot = objectMapper.readTree(response.toString());
                JsonNode candidates = responseRoot.path("candidates");
                if (candidates.isArray() && candidates.size() > 0) {
                    JsonNode textNode = candidates.get(0).path("content").path("parts").get(0).path("text");
                    if (!textNode.isMissingNode()) {
                        return textNode.asText();
                    }
                }
                return "🤖 AI 응답은 왔으나 내용을 해석할 수 없습니다.";
            } else {
                // ❌ 실패 시 (400, 500 등) -> 에러 내용을 읽어서 화면에 보여줌!
                BufferedReader br = new BufferedReader(new InputStreamReader(con.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder errorResponse = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    errorResponse.append(line);
                }

                log.error("Gemini API 에러: {}", errorResponse.toString());

                // 화면에 에러 내용을 직접 보여줘서 원인 파악
                return "❌ 구글 API 오류 (" + responseCode + "): " + errorResponse.toString();
            }

        } catch (Exception e) {
            log.error("Gemini API 연결 실패", e);
            return "❌ 연결 실패: " + e.getMessage();
        }
    }

    private String normalizePosition(String position) {
        if (position == null) {
            return null;
        }
        String trimmed = position.trim();
        return trimmed.isEmpty() ? null : trimmed.toUpperCase(Locale.ROOT);
    }

    private String buildPositionSentence(String normalizedPosition, String myName, String enemyName) {
        String displayPosition = normalizedPosition != null ? normalizedPosition : "UNKNOWN";
        return String.format("나는 [%s] 라인에서 [%s]를 플레이하고, 상대는 [%s]야.", displayPosition, myName, enemyName);
    }
}