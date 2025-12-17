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
    private final ItemMetadataService itemMetadataService;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent";
    private static final String CURRENT_PATCH_VERSION = "25.24";

    public String generateCoaching(Integer myChampionId, Integer enemyChampionId,
                                   double winRate, int totalGames,
                                   double avgKills, double avgDeaths, double avgAssists,
                                   String myPosition,
                                   String coreItemNames) {

        if (geminiApiKey == null || geminiApiKey.trim().length() < 10) {
            return "❌ API 키가 설정되지 않았습니다. application.properties를 확인하세요.";
        }
        String cleanApiKey = geminiApiKey.trim();

        try {
            String myName = championUtil.getChampionName(myChampionId);
            String enemyName = championUtil.getChampionName(enemyChampionId);
            String normalizedPosition = normalizePosition(myPosition);
            String positionSentence = buildPositionSentence(normalizedPosition, myName, enemyName);

            // 1. 진짜 데이터가 있는지 확인 (빈 문자열이나 null 체크)
            boolean hasData = coreItemNames != null && !coreItemNames.isBlank() && !coreItemNames.equals("데이터 부족");

            // ✅ [강력 수정] 블랙리스트를 구체적으로 명시 (선혈포식자, 신파자 등 삭제된 템 원천 차단)
            String systemInstruction = String.format(
                    "당신은 League of Legends (LoL) %s 패치 기준의 최고 전문가입니다.%n" +
                            "🚫 [절대 금지 아이템 목록]: '선혈포식자', '신성한 파괴자', '부서진 여왕의 왕관', '돌풍', '만년서리', '터보 화공 탱크', '자객의 발톱'. 이 아이템들은 게임에서 삭제되었으므로 추천하면 안 됩니다.%n" +
                            "중요 규칙:%n" +
                            "1. 위 금지 아이템 대신 '갈라진 하늘', '월식', '쇼진의 창', '삼위일체', '폭풍 쇄도' 등 현재 존재하는 아이템을 추천하세요.%n" +
                            "2. 챔피언 이름(%s)이 생소하다면 신규 챔피언으로 간주하고, 해당 역할군에 맞춰 합리적인 조언만 하세요.%n",
                    CURRENT_PATCH_VERSION, myName
            );

            String promptText;

            if (hasData) {
                // 아이템 개수 파악 (쉼표로 구분된 문자열이라고 가정)
                String[] items = coreItemNames.split(",");
                int itemCount = 0;
                for (String item : items) {
                    if (!item.trim().isEmpty()) itemCount++;
                }

                if (itemCount >= 3) {
                    // ✅ CASE A: 3개 이상 (완성된 빌드) -> 해당 아이템의 장점 분석
                    promptText = String.format(
                            "%s%n" +
                                    "상황: %s%n" +
                                    "데이터: 승률 %.1f%% (표본 %d게임)%n" +
                                    "🔥 [실제 승리 데이터] 상위권 유저들이 선택한 최종 빌드: [%s]%n" +
                                    "지시 사항:%n" +
                                    "1. 새로운 아이템을 제안하지 말고, 위 코어 아이템들이 이 챔피언과 이 매치업에서 왜 좋은지 설명해라.%n" +
                                    "2. 답변은 한국어로 3줄만 작성하고, 각 줄은 문장 형태여야 한다.%n" +
                                    "3. 첫 줄: 챔피언의 사거리, 스킬 구조를 활용한 라인전 딜교환 패턴 설명%n" +
                                    "4. 둘째 줄: 코어 아이템 각각이 상대 챔피언 대응에 어떤 효과가 있는지 분석%n" +
                                    "5. 셋째 줄: 운영 및 한타 포지셔닝 팁",
                            systemInstruction, positionSentence, winRate, totalGames, coreItemNames
                    );
                } else {
                    // ✅ CASE B: 1~2개 (미완성 빌드) -> 이어달리기 (나머지 템 추천)
                    promptText = String.format(
                            "%s%n" +
                                    "상황: %s%n" +
                                    "데이터: 승률 %.1f%% (표본 %d게임)%n" +
                                    "🔥 [실제 데이터] 이 유저는 게임이 일찍 끝나서 **[%s]** 아이템까지만 구매했습니다.%n" +
                                    "지시 사항:%n" +
                                    "1. 위 아이템을 1~2코어로 인정하고, 그 뒤에 이어서 올리면 좋을 **나머지 핵심 아이템(3, 4코어)을 당신의 지식(%s 패치 기준)으로 추천**해주세요.%n" +
                                    "   (⚠️주의: 선혈포식자, 신파자 등 삭제된 아이템 절대 금지)%n" +
                                    "2. 답변은 한국어로 3줄만 작성하세요.%n" +
                                    "3. 첫 줄: 챔피언의 사거리, 스킬 구조를 활용한 라인전 딜교환 패턴 설명%n" +
                                    "4. 둘째 줄: 구매한 아이템 분석 및 이후 추천할 아이템 빌드와 그 이유%n" +
                                    "5. 셋째 줄: 운영 및 한타 포지셔닝 팁",
                            systemInstruction, positionSentence, winRate, totalGames, coreItemNames, CURRENT_PATCH_VERSION
                    );
                }
            } else {
                // ✅ CASE C: 데이터 없음 (AI 지식 기반 추천) -> 블랙리스트 재강조
                promptText = String.format(
                        "%s%n" +
                                "상황: %s%n" +
                                "현재 통계 데이터가 부족함. 너의 %s 패치 지식을 총동원하여 다음을 한국어로 3줄로 요약해줘.%n" +
                                "요청 사항:%n" +
                                "1. 첫 줄: 챔피언의 사거리, 스킬 메커니즘을 활용한 라인전 딜교환 방식 설명%n" +
                                "2. 둘째 줄: 현재 메타에서 가장 승률이 높은 1, 2, 3코어 아이템 이름을 정확히 명시하고 추천 이유 설명%n" +
                                "   (⚠️절대 금지: 선혈포식자, 신성한 파괴자. 대신 갈라진 하늘/월식/쇼진 등을 고려할 것)%n" +
                                "3. 셋째 줄: 상대 챔피언의 핵심 스킬 대처법 및 운영 팁",
                        systemInstruction, positionSentence, CURRENT_PATCH_VERSION
                );
            }

            // JSON 생성 및 요청 (기존과 동일)
            ObjectNode rootNode = objectMapper.createObjectNode();
            ArrayNode contentsArray = rootNode.putArray("contents");
            ObjectNode contentNode = contentsArray.addObject();
            ArrayNode partsArray = contentNode.putArray("parts");
            ObjectNode partNode = partsArray.addObject();
            partNode.put("text", promptText);

            String jsonInputString = objectMapper.writeValueAsString(rootNode);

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

            int responseCode = con.getResponseCode();

            if (responseCode == 200) {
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
                        String rawText = textNode.asText();
                        // AI 응답 텍스트에서 "아이템(숫자ID)" 패턴을 한글 이름으로 치환
                        return itemMetadataService.replaceItemIdsWithNames(rawText);
                    }
                }
                return "🤖 AI 응답 형식 오류";
            } else {
                BufferedReader br = new BufferedReader(new InputStreamReader(con.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder errorResponse = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    errorResponse.append(line);
                }
                log.error("Gemini API 에러: {}", errorResponse.toString());
                return "❌ 오류: " + errorResponse.toString();
            }

        } catch (Exception e) {
            log.error("Gemini API 연결 실패", e);
            return "❌ 연결 실패: " + e.getMessage();
        }
    }

    private String normalizePosition(String position) {
        if (position == null) return null;
        String trimmed = position.trim();
        return trimmed.isEmpty() ? null : trimmed.toUpperCase(Locale.ROOT);
    }

    private String buildPositionSentence(String normalizedPosition, String myName, String enemyName) {
        String displayPosition = normalizedPosition != null ? normalizedPosition : "UNKNOWN";
        return String.format("나는 [%s] 라인에서 [%s]를 플레이하고, 상대는 [%s]야.", displayPosition, myName, enemyName);
    }
}