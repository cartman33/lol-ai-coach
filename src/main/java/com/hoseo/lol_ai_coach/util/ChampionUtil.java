package com.hoseo.lol_ai_coach.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hoseo.lol_ai_coach.dto.ChampionDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Component
public class ChampionUtil {
    
    // 신규 챔피언 ID 상수 (TODO: 실제 Riot ID 확인 후 변경)
    // 임시 ID 부여 (서로 달라야 함!)
    public static final int MEL_ID = 99001;
    public static final int YUNARA_ID = 99002;
    public static final int JAHEN_ID = 99003;
    
    // 챔피언 ID -> 영어 이름(Key) 매핑
    private static final Map<Integer, String> CHAMPION_ID_TO_KEY = new HashMap<>();
    
    // 챔피언 ID -> 한글 이름 매핑
    private static final Map<Integer, String> CHAMPION_ID_TO_NAME = new HashMap<>();
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${riot.ddragon.version:14.23.1}")
    private String ddragonVersion;
    
    /**
     * 애플리케이션 시작 시 Riot Data Dragon API에서 챔피언 데이터를 동적으로 로딩합니다.
     */
    @PostConstruct
    public void loadChampionsFromApi() {
        log.info("🔄 챔피언 데이터 동적 로딩 시작 (버전: {})", ddragonVersion);
        
        try {
            String apiUrl = String.format(
                "https://ddragon.leagueoflegends.com/cdn/%s/data/ko_KR/champion.json",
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
                    Iterator<Map.Entry<String, JsonNode>> fields = dataNode.fields();
                    while (fields.hasNext()) {
                        Map.Entry<String, JsonNode> entry = fields.next();
                        String key = entry.getKey();
                        JsonNode championData = entry.getValue();
                        
                        int id = championData.path("key").asInt();
                        String name = championData.path("name").asText("");
                        
                        CHAMPION_ID_TO_KEY.put(id, key);
                        CHAMPION_ID_TO_NAME.put(id, name);
                        loadedCount++;
                    }
                }
                
                log.info("✅ API에서 {}개 챔피언 데이터 로딩 완료", loadedCount);
                
                // 수동 보정 적용
                applyManualOverrides();
                
                // 신규 챔피언 커스텀 매핑 추가
                addCustomMappings();
                
                log.info("✅ 챔피언 데이터 초기화 완료 (총 {}개)", CHAMPION_ID_TO_KEY.size());
            } else {
                log.error("❌ API 호출 실패: HTTP {}", connection.getResponseCode());
                // API 실패 시 기본 데이터 로드 (폴백)
                loadFallbackData();
            }
        } catch (Exception e) {
            log.error("❌ 챔피언 데이터 로딩 중 오류 발생: {}", e.getMessage(), e);
            // 오류 발생 시 기본 데이터 로드 (폴백)
            loadFallbackData();
        }
    }
    
    /**
     * API 로딩 후 누락되거나 잘못된 데이터를 수동으로 보정합니다.
     */
    private void applyManualOverrides() {
        log.info("🔧 수동 보정 적용 중...");
        
        // 크산테 (K'Sante): ID 897
        overrideChampion(897, "KSante", "크산테");
        
        // 암베사 (Ambessa): ID 799
        overrideChampion(799, "Ambessa", "암베사");
        
        // 오로라 (Aurora): ID 893
        overrideChampion(893, "Aurora", "오로라");
        
        // 스몰더 (Smolder): ID 901
        overrideChampion(901, "Smolder", "스몰더");
        
        // 흐웨이 (Hwei): ID 910
        overrideChampion(910, "Hwei", "흐웨이");
        
        // 애니비아 (Anivia): 한글명 "애니비아" (오타 수정)
        overrideChampion(34, "Anivia", "애니비아");
        
        log.info("✅ 수동 보정 완료");
    }
    
    /**
     * 챔피언 정보를 수동으로 덮어씁니다.
     */
    private void overrideChampion(int id, String key, String name) {
        CHAMPION_ID_TO_KEY.put(id, key);
        CHAMPION_ID_TO_NAME.put(id, name);
        log.debug("  - 보정: ID={}, Key={}, Name={}", id, key, name);
    }
    
    /**
     * 신규 챔피언(멜, 유나라, 자헨) 커스텀 매핑을 추가합니다.
     * 로컬 이미지 경로를 사용하여 CDN에 없는 챔피언을 지원합니다.
     */
    private void addCustomMappings() {
        log.info("🔧 신규 챔피언 커스텀 매핑 추가 중...");
        
        // 멜 (Mel): 로컬 이미지 경로 사용
        CHAMPION_ID_TO_KEY.put(MEL_ID, "/images/custom/Mel.png");
        CHAMPION_ID_TO_NAME.put(MEL_ID, "멜");
        log.info("  - 멜 (Mel) 매핑 추가: ID={}, 이미지={}", MEL_ID, "/images/custom/Mel.png");
        
        // 유나라 (Yunara): 로컬 이미지 경로 사용
        CHAMPION_ID_TO_KEY.put(YUNARA_ID, "/images/custom/Yunara.png");
        CHAMPION_ID_TO_NAME.put(YUNARA_ID, "유나라");
        log.info("  - 유나라 (Yunara) 매핑 추가: ID={}, 이미지={}", YUNARA_ID, "/images/custom/Yunara.png");
        
        // 자헨 (Jahen): 로컬 이미지 경로 사용
        CHAMPION_ID_TO_KEY.put(JAHEN_ID, "/images/custom/Jahen.png");
        CHAMPION_ID_TO_NAME.put(JAHEN_ID, "자헨");
        log.info("  - 자헨 (Jahen) 매핑 추가: ID={}, 이미지={}", JAHEN_ID, "/images/custom/Jahen.png");
        
        log.info("✅ 신규 챔피언 커스텀 매핑 완료");
    }
    
    /**
     * API 실패 시 사용할 기본 데이터 (폴백)
     */
    private void loadFallbackData() {
        log.warn("⚠️ 폴백 데이터 로드 중...");
        // 최소한의 기본 데이터만 로드
        overrideChampion(1, "Annie", "애니");
        overrideChampion(103, "Ahri", "아리");
        overrideChampion(266, "Aatrox", "아트록스");
        log.warn("⚠️ 폴백 데이터 로드 완료 (제한적)");
    }
    
    /**
     * 챔피언 ID로 영어 이름(Key)을 가져옵니다.
     * 예: 103 -> "Ahri", 23 -> "Tryndamere"
     * 없는 ID는 기본값 "Aatrox" 반환 (에러 방지)
     */
    public String getChampionKey(Integer championId) {
        if (championId == null) {
            return "Aatrox"; // 기본값
        }
        return CHAMPION_ID_TO_KEY.getOrDefault(championId, "Aatrox"); // 기본값으로 Aatrox 사용
    }
    
    /**
     * int 타입 오버로드
     */
    public String getChampionKey(int championId) {
        return getChampionKey(Integer.valueOf(championId));
    }
    
    /**
     * 챔피언 ID로 한글 이름을 가져옵니다.
     * 예: 103 -> "아리"
     */
    public String getChampionName(Integer championId) {
        return CHAMPION_ID_TO_NAME.getOrDefault(championId, "알 수 없음");
    }
    
    /**
     * 챔피언 영어 이름(Key)으로 ID를 가져옵니다.
     */
    public Integer getChampionIdByKey(String championKey) {
        return CHAMPION_ID_TO_KEY.entrySet().stream()
            .filter(entry -> entry.getValue().equalsIgnoreCase(championKey))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 챔피언 한글 이름으로 ID를 가져옵니다.
     */
    public Integer getChampionIdByName(String championName) {
        return CHAMPION_ID_TO_NAME.entrySet().stream()
            .filter(entry -> entry.getValue().equals(championName))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 모든 챔피언의 DTO 리스트를 반환합니다.
     * 이름순(가나다)으로 정렬된 List<ChampionDto>를 반환합니다.
     */
    public List<ChampionDto> getAllChampions() {
        List<ChampionDto> championList = new ArrayList<>();
        
        for (Map.Entry<Integer, String> entry : CHAMPION_ID_TO_KEY.entrySet()) {
            Integer id = entry.getKey();
            String key = entry.getValue();
            String name = CHAMPION_ID_TO_NAME.getOrDefault(id, "알 수 없음");
            championList.add(new ChampionDto(id, key, name));
        }
        
        // 이름순(가나다)으로 정렬
        championList.sort(Comparator.comparing(ChampionDto::getName, 
            Comparator.nullsLast(Comparator.naturalOrder())));
        
        return championList;
    }
    
    /**
     * 챔피언 이미지 URL을 생성합니다 (영어 Key 사용).
     * 로컬 이미지 경로(/로 시작)인 경우 그대로 반환하고, 
     * 그 외의 경우 CDN URL을 생성합니다.
     */
    public String getChampionImageUrl(Integer championId) {
        String championKey = getChampionKey(championId);
        
        // 로컬 이미지 경로인 경우 (커스텀 챔피언)
        if (championKey != null && championKey.startsWith("/")) {
            return championKey;
        }
        
        // CDN 이미지 경로 생성
        return String.format(
            "https://ddragon.leagueoflegends.com/cdn/%s/img/champion/%s.png",
            ddragonVersion, championKey
        );
    }
    
    /**
     * 현재 Data Dragon 버전을 반환합니다.
     */
    public String getDdragonVersion() {
        return ddragonVersion;
    }
}
