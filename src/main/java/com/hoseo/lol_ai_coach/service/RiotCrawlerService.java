package com.hoseo.lol_ai_coach.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hoseo.lol_ai_coach.entity.MatchData;
import com.hoseo.lol_ai_coach.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiotCrawlerService {
    
    private final MatchRepository matchRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${riot.api.key:}")
    private String apiKey;
    
    private static final String BASE_URL = "https://kr.api.riotgames.com";
    private static final int RATE_LIMIT_DELAY_MS = 1200; // API Rate Limit 준수를 위한 대기 시간 (1.2초)
    private static final int MAX_TARGET_COUNT = 200; // 최대 목표 게임 수
    private static final int MAX_MATCHES_PER_PLAYER = 20; // 플레이어당 최대 매치 수
    private static final int MAX_API_CALLS_PER_CYCLE = 80; // 한 사이클당 최대 API 호출 수 (Rate Limit 안전 장치)
    
    // 캐싱된 유저 목록 (스케줄러에서 재사용)
    private List<String> cachedChallengerSummonerIds = new ArrayList<>();
    private List<String> cachedGrandmasterSummonerIds = new ArrayList<>();
    private List<String> cachedMasterSummonerIds = new ArrayList<>();
    private long lastCacheUpdateTime = 0;
    private static final long CACHE_DURATION_MS = 3600000; // 1시간마다 캐시 갱신
    
    /**
     * 챌린저 리그의 플레이어 목록을 가져옵니다.
     */
    public List<String> getChallengerSummonerIds() {
        List<String> summonerIds = new ArrayList<>();
        
        try {
            String urlStr = BASE_URL + "/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5?api_key=" + apiKey;
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode entries = rootNode.get("entries");
                
                if (entries != null && entries.isArray()) {
                    for (JsonNode entry : entries) {
                        String summonerId = entry.get("summonerId").asText();
                        summonerIds.add(summonerId);
                    }
                }
                
                log.info("챌린저 플레이어 {}명 수집 완료", summonerIds.size());
            } else {
                log.error("챌린저 리그 조회 실패. 응답 코드: {}", responseCode);
            }
        } catch (Exception e) {
            log.error("챌린저 리그 조회 중 오류 발생", e);
        }
        
        return summonerIds;
    }
    
    /**
     * 그랜드마스터 리그의 플레이어 목록을 가져옵니다.
     */
    public List<String> getGrandmasterSummonerIds() {
        List<String> summonerIds = new ArrayList<>();
        
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS); // Rate Limit 준수
            
            String urlStr = BASE_URL + "/lol/league/v4/grandmasterleagues/by-queue/RANKED_SOLO_5x5?api_key=" + apiKey;
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode entries = rootNode.get("entries");
                
                if (entries != null && entries.isArray()) {
                    for (JsonNode entry : entries) {
                        String summonerId = entry.get("summonerId").asText();
                        summonerIds.add(summonerId);
                    }
                }
                
                log.info("그랜드마스터 플레이어 {}명 수집 완료", summonerIds.size());
            } else if (responseCode == 429) {
                log.warn("Rate Limit 도달. 그랜드마스터 리그 조회 중단.");
                return summonerIds; // 현재까지 수집한 데이터 반환
            } else {
                log.error("그랜드마스터 리그 조회 실패. 응답 코드: {}", responseCode);
            }
        } catch (Exception e) {
            log.error("그랜드마스터 리그 조회 중 오류 발생", e);
        }
        
        return summonerIds;
    }
    
    /**
     * 마스터 리그의 플레이어 목록을 가져옵니다.
     */
    public List<String> getMasterSummonerIds() {
        List<String> summonerIds = new ArrayList<>();
        
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS); // Rate Limit 준수
            
            String urlStr = BASE_URL + "/lol/league/v4/masterleagues/by-queue/RANKED_SOLO_5x5?api_key=" + apiKey;
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode entries = rootNode.get("entries");
                
                if (entries != null && entries.isArray()) {
                    for (JsonNode entry : entries) {
                        String summonerId = entry.get("summonerId").asText();
                        summonerIds.add(summonerId);
                    }
                }
                
                log.info("마스터 플레이어 {}명 수집 완료", summonerIds.size());
            } else if (responseCode == 429) {
                log.warn("Rate Limit 도달. 마스터 리그 조회 중단.");
                return summonerIds; // 현재까지 수집한 데이터 반환
            } else {
                log.error("마스터 리그 조회 실패. 응답 코드: {}", responseCode);
            }
        } catch (Exception e) {
            log.error("마스터 리그 조회 중 오류 발생", e);
        }
        
        return summonerIds;
    }
    
    /**
     * SummonerId로 PUUID를 가져옵니다.
     */
    public String getPuuidBySummonerId(String summonerId) {
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS); // Rate Limit 준수
            
            String urlStr = BASE_URL + "/lol/summoner/v4/summoners/" + summonerId + "?api_key=" + apiKey;
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                return rootNode.get("puuid").asText();
            } else if (responseCode == 429) {
                log.warn("Rate Limit 도달. PUUID 조회 중단. SummonerId: {}", summonerId);
                return null; // Rate Limit 도달 시 null 반환
            } else {
                log.warn("PUUID 조회 실패. SummonerId: {}, 응답 코드: {}", summonerId, responseCode);
            }
        } catch (Exception e) {
            log.error("PUUID 조회 중 오류 발생. SummonerId: {}", summonerId, e);
        }
        
        return null;
    }
    
    /**
     * PUUID로 매치 ID 목록을 가져옵니다.
     */
    public List<String> getMatchIdsByPuuid(String puuid, int start, int count) {
        List<String> matchIds = new ArrayList<>();
        
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS); // Rate Limit 준수
            
            String urlStr = String.format(
                "https://asia.api.riotgames.com/lol/match/v5/matches/by-puuid/%s/ids?start=%d&count=%d&api_key=%s",
                puuid, start, count, apiKey
            );
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                if (rootNode.isArray()) {
                    for (JsonNode matchIdNode : rootNode) {
                        matchIds.add(matchIdNode.asText());
                    }
                }
            } else if (responseCode == 429) {
                log.warn("Rate Limit 도달. 매치 ID 목록 조회 중단. PUUID: {}", puuid);
            } else {
                log.warn("매치 ID 목록 조회 실패. PUUID: {}, 응답 코드: {}", puuid, responseCode);
            }
        } catch (Exception e) {
            log.error("매치 ID 목록 조회 중 오류 발생. PUUID: {}", puuid, e);
        }
        
        return matchIds;
    }
    
    /**
     * 매치 ID로 상세 매치 데이터를 가져옵니다.
     */
    public MatchData getMatchDataByMatchId(String matchId) {
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS); // Rate Limit 준수
            
            String urlStr = "https://asia.api.riotgames.com/lol/match/v5/matches/" + matchId + "?api_key=" + apiKey;
            URL url = new URL(urlStr);
            
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            
            int responseCode = connection.getResponseCode();
            
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                
                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode info = rootNode.get("info");
                
                if (info != null) {
                    MatchData matchData = MatchData.builder()
                        .matchId(matchId)
                        .gameCreation(info.get("gameCreation").asLong())
                        .gameDuration(info.get("gameDuration").asLong())
                        .queueId(info.get("queueId").asInt())
                        .participants(parseParticipants(info.get("participants")))
                        .build();
                    
                    return matchData;
                }
            } else if (responseCode == 429) {
                log.warn("Rate Limit 도달. 매치 데이터 조회 중단. MatchId: {}", matchId);
            } else {
                log.warn("매치 데이터 조회 실패. MatchId: {}, 응답 코드: {}", matchId, responseCode);
            }
        } catch (Exception e) {
            log.error("매치 데이터 조회 중 오류 발생. MatchId: {}", matchId, e);
        }
        
        return null;
    }
    
    /**
     * 참가자 정보를 파싱합니다.
     */
    private List<MatchData.Participant> parseParticipants(JsonNode participantsNode) {
        List<MatchData.Participant> participants = new ArrayList<>();
        
        if (participantsNode != null && participantsNode.isArray()) {
            for (JsonNode participantNode : participantsNode) {
                MatchData.Participant participant = MatchData.Participant.builder()
                    .championId(participantNode.get("championId").asInt())
                    .teamId(participantNode.get("teamId").asInt())
                    .win(participantNode.get("win").asBoolean())
                    .kills(participantNode.get("kills").asInt())
                    .deaths(participantNode.get("deaths").asInt())
                    .assists(participantNode.get("assists").asInt())
                    .lane(participantNode.has("lane") ? participantNode.get("lane").asText() : "NONE")
                    .role(participantNode.has("role") ? participantNode.get("role").asText() : "NONE")
                    .totalDamageDealt(participantNode.has("totalDamageDealtToChampions") ? 
                        participantNode.get("totalDamageDealtToChampions").asInt() : 0)
                    .totalDamageTaken(participantNode.has("totalDamageTaken") ? 
                        participantNode.get("totalDamageTaken").asInt() : 0)
                    .goldEarned(participantNode.has("goldEarned") ? 
                        participantNode.get("goldEarned").asInt() : 0)
                    .level(participantNode.has("champLevel") ? 
                        participantNode.get("champLevel").asInt() : 1)
                    .build();
                
                participants.add(participant);
            }
        }
        
        return participants;
    }
    
    /**
     * 티어 캐스케이딩 방식으로 고티어 매치 데이터를 수집하여 Elasticsearch에 저장합니다.
     * CHALLENGER → GRANDMASTER → MASTER 순서로 수집하며, 최대 200게임까지 수집합니다.
     * 
     * @param targetCount 목표 게임 수 (최대 200)
     * @return 수집된 티어 정보 (챌린저/그랜드마스터/마스터)
     */
    public TierCollectionInfo crawlAndSaveHighTierMatches(int targetCount) {
        // 목표 게임 수를 최대값으로 제한
        int actualTarget = Math.min(targetCount, MAX_TARGET_COUNT);
        log.info("고티어 매치 데이터 수집 시작. 목표: {}건", actualTarget);
        
        int savedCount = 0;
        List<String> collectedTiers = new ArrayList<>();
        boolean rateLimitReached = false;
        
        // 1단계: CHALLENGER 리그 수집
        log.info("=== 1단계: CHALLENGER 리그 수집 시작 ===");
        List<String> challengerSummonerIds = getChallengerSummonerIds();
        if (!challengerSummonerIds.isEmpty()) {
            savedCount = collectMatchesFromSummoners(challengerSummonerIds, savedCount, actualTarget, "CHALLENGER");
            if (savedCount > 0 && !collectedTiers.contains("CHALLENGER")) {
                collectedTiers.add("CHALLENGER");
            }
        }
        
        // 2단계: GRANDMASTER 리그 수집 (부족한 경우)
        if (savedCount < actualTarget && !rateLimitReached) {
            log.info("=== 2단계: GRANDMASTER 리그 수집 시작 (부족분: {}게임) ===", actualTarget - savedCount);
            List<String> grandmasterSummonerIds = getGrandmasterSummonerIds();
            if (!grandmasterSummonerIds.isEmpty()) {
                int beforeCount = savedCount;
                savedCount = collectMatchesFromSummoners(grandmasterSummonerIds, savedCount, actualTarget, "GRANDMASTER");
                if (savedCount > beforeCount && !collectedTiers.contains("GRANDMASTER")) {
                    collectedTiers.add("GRANDMASTER");
                }
            }
        }
        
        // 3단계: MASTER 리그 수집 (여전히 부족한 경우)
        if (savedCount < actualTarget && !rateLimitReached) {
            log.info("=== 3단계: MASTER 리그 수집 시작 (부족분: {}게임) ===", actualTarget - savedCount);
            List<String> masterSummonerIds = getMasterSummonerIds();
            if (!masterSummonerIds.isEmpty()) {
                int beforeCount = savedCount;
                savedCount = collectMatchesFromSummoners(masterSummonerIds, savedCount, actualTarget, "MASTER");
                if (savedCount > beforeCount && !collectedTiers.contains("MASTER")) {
                    collectedTiers.add("MASTER");
                }
            }
        }
        
        log.info("데이터 수집 완료. 총 저장된 매치: {}건 / 목표: {}건, 수집 티어: {}", 
                savedCount, actualTarget, collectedTiers);
        
        return TierCollectionInfo.builder()
                .totalMatches(savedCount)
                .collectedTiers(collectedTiers)
                .build();
    }
    
    /**
     * Summoner 목록에서 매치 데이터를 수집합니다.
     * 
     * @param summonerIds Summoner ID 목록
     * @param currentCount 현재까지 수집된 매치 수
     * @param targetCount 목표 매치 수
     * @param tierName 티어 이름 (로깅용)
     * @return 수집 완료 후 총 매치 수
     */
    private int collectMatchesFromSummoners(List<String> summonerIds, int currentCount, 
                                            int targetCount, String tierName) {
        int savedCount = currentCount;
        boolean rateLimitReached = false;
        
        for (String summonerId : summonerIds) {
            if (savedCount >= targetCount || rateLimitReached) {
                break;
            }
            
            String puuid = getPuuidBySummonerId(summonerId);
            if (puuid == null) {
                // Rate Limit 도달 시 null 반환 가능
                if (savedCount == currentCount) {
                    rateLimitReached = true;
                    log.warn("Rate Limit 도달 가능성. {} 티어 수집 중단.", tierName);
                }
                continue;
            }
            
            // 각 플레이어당 최대 매치 수집
            List<String> matchIds = getMatchIdsByPuuid(puuid, 0, MAX_MATCHES_PER_PLAYER);
            
            for (String matchId : matchIds) {
                if (savedCount >= targetCount) {
                    break;
                }
                
                // 이미 저장된 매치인지 확인
                if (matchRepository.existsById(matchId)) {
                    log.debug("이미 저장된 매치: {}", matchId);
                    continue;
                }
                
                MatchData matchData = getMatchDataByMatchId(matchId);
                if (matchData != null) {
                    try {
                        matchRepository.save(matchData);
                        savedCount++;
                        log.info("✅ [{}/{}] {} 티어 매치 데이터 수집 완료: {}", 
                                savedCount, targetCount, tierName, matchId);
                    } catch (Exception e) {
                        log.error("매치 데이터 저장 실패: {}", matchId, e);
                    }
                } else {
                    // Rate Limit 도달 가능성 체크
                    if (savedCount == currentCount) {
                        rateLimitReached = true;
                        log.warn("Rate Limit 도달 가능성. {} 티어 수집 중단.", tierName);
                        break;
                    }
                }
            }
        }
        
        return savedCount;
    }
    
    /**
     * 티어 캐스케이딩 수집 정보
     */
    @lombok.Data
    @lombok.Builder
    public static class TierCollectionInfo {
        private int totalMatches;
        private List<String> collectedTiers; // CHALLENGER, GRANDMASTER, MASTER
    }
    
    /**
     * 무한 스케줄러: 2분마다 자동으로 실행되어 데이터를 지속적으로 수집합니다.
     * Rate Limit 안전 장치: 한 사이클당 최대 80회의 API 호출만 수행합니다.
     */
    @Scheduled(fixedDelay = 120000) // 2분(120초) 간격
    public void continuousDataCollection() {
        log.info("🔄 [스케줄러] 데이터 수집 사이클 시작");
        
        int requestCount = 0; // API 호출 횟수 카운터
        int savedCount = 0;
        
        try {
            // 캐시된 유저 목록 갱신 (1시간마다)
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastCacheUpdateTime > CACHE_DURATION_MS || 
                cachedChallengerSummonerIds.isEmpty()) {
                log.info("📋 유저 목록 캐시 갱신 중...");
                cachedChallengerSummonerIds = getChallengerSummonerIds();
                requestCount++; // 리그 조회는 API 호출로 카운트
                
                if (requestCount < MAX_API_CALLS_PER_CYCLE) {
                    Thread.sleep(RATE_LIMIT_DELAY_MS);
                    cachedGrandmasterSummonerIds = getGrandmasterSummonerIds();
                    requestCount++;
                }
                
                if (requestCount < MAX_API_CALLS_PER_CYCLE) {
                    Thread.sleep(RATE_LIMIT_DELAY_MS);
                    cachedMasterSummonerIds = getMasterSummonerIds();
                    requestCount++;
                }
                
                lastCacheUpdateTime = currentTime;
                log.info("✅ 유저 목록 캐시 갱신 완료 (챌린저: {}, 그랜드마스터: {}, 마스터: {})",
                        cachedChallengerSummonerIds.size(), 
                        cachedGrandmasterSummonerIds.size(), 
                        cachedMasterSummonerIds.size());
            }
            
            // 모든 티어의 유저 목록을 합치고 섞기
            List<String> allSummonerIds = new ArrayList<>();
            allSummonerIds.addAll(cachedChallengerSummonerIds);
            allSummonerIds.addAll(cachedGrandmasterSummonerIds);
            allSummonerIds.addAll(cachedMasterSummonerIds);
            
            if (allSummonerIds.isEmpty()) {
                log.warn("⚠️ 수집할 유저 목록이 없습니다.");
                return;
            }
            
            // Collections.shuffle()로 매번 다른 유저 선택
            Collections.shuffle(allSummonerIds);
            log.info("🎲 {}명의 유저 중 무작위로 선택하여 수집 시작", allSummonerIds.size());
            
            // 유저별로 매치 수집 (Rate Limit 체크)
            for (String summonerId : allSummonerIds) {
                if (requestCount >= MAX_API_CALLS_PER_CYCLE) {
                    log.info("⏸️ [스케줄러] API 호출 한도 도달 ({}회). 다음 사이클을 기다립니다.", requestCount);
                    break;
                }
                
                // PUUID 조회 (API 호출 1회)
                String puuid = getPuuidBySummonerId(summonerId);
                requestCount++;
                
                if (puuid == null) {
                    continue;
                }
                
                // 매치 ID 목록 조회 (API 호출 1회)
                if (requestCount >= MAX_API_CALLS_PER_CYCLE) {
                    break;
                }
                List<String> matchIds = getMatchIdsByPuuid(puuid, 0, MAX_MATCHES_PER_PLAYER);
                requestCount++;
                
                // 각 매치 상세 정보 조회 및 저장
                for (String matchId : matchIds) {
                    if (requestCount >= MAX_API_CALLS_PER_CYCLE) {
                        break;
                    }
                    
                    // 이미 저장된 매치인지 확인 (DB 조회는 API 호출이 아니므로 카운트 안 함)
                    if (matchRepository.existsById(matchId)) {
                        continue;
                    }
                    
                    // 매치 상세 정보 조회 (API 호출 1회)
                    MatchData matchData = getMatchDataByMatchId(matchId);
                    requestCount++;
                    
                    if (matchData != null) {
                        try {
                            matchRepository.save(matchData);
                            savedCount++;
                            log.info("✅ [스케줄러] [{}/{}] 매치 데이터 수집 완료: {}", 
                                    savedCount, requestCount, matchId);
                        } catch (Exception e) {
                            log.error("매치 데이터 저장 실패: {}", matchId, e);
                        }
                    }
                }
            }
            
            log.info("✅ [스케줄러] 사이클 완료. 저장된 매치: {}건, API 호출: {}회", savedCount, requestCount);
            
        } catch (Exception e) {
            log.error("❌ [스케줄러] 데이터 수집 중 오류 발생", e);
        }
    }
    
    /**
     * @deprecated 이 메서드는 crawlAndSaveHighTierMatches로 대체되었습니다.
     * 하위 호환성을 위해 유지되지만, 새로운 코드에서는 crawlAndSaveHighTierMatches를 사용하세요.
     */
    @Deprecated
    public void crawlAndSaveChallengerMatches(int targetCount) {
        log.warn("crawlAndSaveChallengerMatches는 deprecated입니다. crawlAndSaveHighTierMatches를 사용하세요.");
        crawlAndSaveHighTierMatches(targetCount);
    }
}

