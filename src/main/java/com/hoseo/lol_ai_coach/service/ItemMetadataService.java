package com.hoseo.lol_ai_coach.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class ItemMetadataService {
    
    // 아이템 ID -> 한글 이름 매핑
    private static final Map<Integer, String> ITEM_ID_TO_NAME = new HashMap<>();
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${riot.ddragon.version:14.23.1}")
    private String ddragonVersion;
    
    // "아이템(숫자ID)" 패턴을 찾기 위한 정규식
    private static final Pattern ITEM_PATTERN = Pattern.compile("아이템\\((\\d+)\\)");
    
    /**
     * 애플리케이션 시작 시 Riot Data Dragon API에서 아이템 데이터를 동적으로 로딩합니다.
     */
    @PostConstruct
    public void loadItemsFromApi() {
        log.info("🔄 아이템 데이터 동적 로딩 시작 (버전: {})", ddragonVersion);
        
        try {
            String apiUrl = String.format(
                "https://ddragon.leagueoflegends.com/cdn/%s/data/ko_KR/item.json",
                ddragonVersion
            );
            
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            
            if (connection.getResponseCode() == 200) {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)
                );
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode dataNode = rootNode.path("data");
                
                int loadedCount = 0;
                if (dataNode.isObject()) {
                    var fields = dataNode.fields();
                    while (fields.hasNext()) {
                        var entry = fields.next();
                        String itemKey = entry.getKey();
                        JsonNode itemData = entry.getValue();
                        
                        // item.json의 키는 문자열 형태의 아이템 ID (예: "1001")
                        int itemId;
                        try {
                            itemId = Integer.parseInt(itemKey);
                        } catch (NumberFormatException e) {
                            // 숫자가 아닌 키는 스킵
                            continue;
                        }
                        
                        // "name" 필드에서 한글 이름 추출
                        String name = itemData.path("name").asText("");
                        
                        // 빈 이름이거나 특수 아이템(와드, 포션 등)은 제외하지 않고 모두 저장
                        if (!name.isEmpty()) {
                            ITEM_ID_TO_NAME.put(itemId, name);
                            loadedCount++;
                        }
                    }
                }
                
                log.info("✅ API에서 {}개 아이템 데이터 로딩 완료", loadedCount);
            } else {
                log.error("❌ 아이템 API 호출 실패: HTTP {}", connection.getResponseCode());
                // API 실패 시 기본 데이터 로드 (폴백)
                loadFallbackData();
            }
        } catch (Exception e) {
            log.error("❌ 아이템 데이터 로딩 중 오류 발생: {}", e.getMessage(), e);
            // 오류 발생 시 기본 데이터 로드 (폴백)
            loadFallbackData();
        }
    }
    
    /**
     * API 실패 시 사용할 기본 데이터 (폴백)
     */
    private void loadFallbackData() {
        log.warn("⚠️ 아이템 폴백 데이터 로드 중...");
        // 최소한의 기본 데이터만 로드
        ITEM_ID_TO_NAME.put(1001, "장화");
        ITEM_ID_TO_NAME.put(3078, "삼위일체");
        ITEM_ID_TO_NAME.put(6673, "불멸의 철갑궁");
        log.warn("⚠️ 아이템 폴백 데이터 로드 완료 (제한적)");
    }
    
    /**
     * 아이템 ID로 한글 이름을 가져옵니다.
     * 
     * @param itemId 아이템 ID
     * @return 한글 이름, 없으면 null
     */
    public String getItemName(Integer itemId) {
        if (itemId == null || itemId <= 0) {
            return null;
        }
        return ITEM_ID_TO_NAME.get(itemId);
    }
    
    /**
     * 입력된 문자열에서 "아이템(숫자ID)" 패턴을 찾아 실제 한글 아이템 이름으로 치환합니다.
     * 
     * 예: "아이템(1001)" -> "장화"
     *     "아이템(3078), 아이템(6673)" -> "삼위일체, 불멸의 철갑궁"
     * 
     * @param text 치환할 텍스트
     * @return 치환된 텍스트
     */
    public String replaceItemIdsWithNames(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        StringBuffer result = new StringBuffer();
        Matcher matcher = ITEM_PATTERN.matcher(text);
        
        while (matcher.find()) {
            String itemIdStr = matcher.group(1);
            try {
                int itemId = Integer.parseInt(itemIdStr);
                String itemName = getItemName(itemId);
                
                if (itemName != null && !itemName.isEmpty()) {
                    // 한글 이름으로 치환
                    matcher.appendReplacement(result, Matcher.quoteReplacement(itemName));
                } else {
                    // 매핑이 없으면 그대로 유지 (또는 "알 수 없는 아이템" 등으로 변경 가능)
                    matcher.appendReplacement(result, Matcher.quoteReplacement("아이템(" + itemId + ")"));
                }
            } catch (NumberFormatException e) {
                // 숫자 파싱 실패 시 그대로 유지
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        
        matcher.appendTail(result);
        return result.toString();
    }
    
    /**
     * 아이템 ID 리스트를 한글 이름 리스트로 변환합니다.
     * 
     * @param itemIds 아이템 ID 리스트
     * @return 한글 이름 리스트
     */
    public java.util.List<String> getItemNames(java.util.List<Integer> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        
        return itemIds.stream()
                .filter(id -> id != null && id > 0)
                .map(this::getItemName)
                .filter(name -> name != null && !name.isEmpty())
                .distinct()
                .toList();
    }
}

