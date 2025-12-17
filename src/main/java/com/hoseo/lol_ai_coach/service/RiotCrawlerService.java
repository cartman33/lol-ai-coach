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
    private static final int RATE_LIMIT_DELAY_MS = 1200;
    private static final int MAX_MATCHES_PER_PLAYER = 20;
    private static final int MAX_API_CALLS_PER_CYCLE = 80;

    // 캐싱된 유저 목록 (PUUID 저장)
    private List<String> cachedPuuids = new ArrayList<>();
    private long lastCacheUpdateTime = 0;
    private static final long CACHE_DURATION_MS = 3600000; // 1시간

    /**
     * 리그 정보에서 바로 PUUID 목록을 추출합니다.
     */
    private List<String> fetchLeaguePuuids(String leagueUrl) {
        List<String> puuids = new ArrayList<>();
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS);

            URL url = new URL(leagueUrl + "?api_key=" + apiKey);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            if (connection.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode entries = rootNode.path("entries");

                if (!entries.isMissingNode() && entries.isArray()) {
                    for (JsonNode entry : entries) {
                        // summonerId 대신 puuid가 있으면 바로 가져오고, 없으면 summonerId로 조회
                        if (entry.has("puuid")) {
                            puuids.add(entry.get("puuid").asText());
                        } else if (entry.has("summonerId")) {
                            // summonerId만 있는 경우 변환 필요 (API 호출 추가됨)
                            String puuid = getPuuidBySummonerId(entry.get("summonerId").asText());
                            if (puuid != null) puuids.add(puuid);
                        }
                    }
                }
                log.info("리그 정보 조회 성공: {}명(PUUID) 수집", puuids.size());
            } else {
                log.warn("리그 조회 실패: {}", connection.getResponseCode());
            }
        } catch (Exception e) {
            log.error("리그 조회 중 예외: {}", e.getMessage());
        }
        return puuids;
    }

    // PUUID 변환 메서드 (필요할 때만 사용)
    public String getPuuidBySummonerId(String summonerId) {
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS);
            String urlStr = BASE_URL + "/lol/summoner/v4/summoners/" + summonerId + "?api_key=" + apiKey;
            URL url = new URL(urlStr);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            if (connection.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();
                return objectMapper.readTree(response.toString()).path("puuid").asText(null);
            }
        } catch (Exception e) {
            log.error("PUUID 변환 실패: {}", e.getMessage());
        }
        return null;
    }

    // 매치 ID 목록 조회
    public List<String> getMatchIdsByPuuid(String puuid, int start, int count) {
        List<String> matchIds = new ArrayList<>();
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS);
            String urlStr = String.format(
                    "https://asia.api.riotgames.com/lol/match/v5/matches/by-puuid/%s/ids?start=%d&count=%d&api_key=%s",
                    puuid, start, count, apiKey
            );
            URL url = new URL(urlStr);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            if (connection.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JsonNode rootNode = objectMapper.readTree(response.toString());
                if (rootNode.isArray()) {
                    for (JsonNode matchIdNode : rootNode) matchIds.add(matchIdNode.asText());
                }
            }
        } catch (Exception e) {
            log.error("매치 리스트 조회 실패: {}", e.getMessage());
        }
        return matchIds;
    }

    // 매치 상세 조회 (기존 유지)
    public MatchData getMatchDataByMatchId(String matchId) {
        try {
            Thread.sleep(RATE_LIMIT_DELAY_MS);
            String urlStr = "https://asia.api.riotgames.com/lol/match/v5/matches/" + matchId + "?api_key=" + apiKey;
            URL url = new URL(urlStr);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            if (connection.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JsonNode rootNode = objectMapper.readTree(response.toString());
                JsonNode info = rootNode.path("info");

                if (!info.isMissingNode()) {
                    return MatchData.builder()
                            .matchId(matchId)
                            .gameCreation(info.path("gameCreation").asLong(0))
                            .gameDuration(info.path("gameDuration").asLong(0))
                            .queueId(info.path("queueId").asInt(0))
                            .participants(parseParticipants(info.path("participants")))
                            .build();
                }
            }
        } catch (Exception e) {
            log.error("매치 상세 조회 실패: {}", e.getMessage());
        }
        return null;
    }

    private List<MatchData.Participant> parseParticipants(JsonNode participantsNode) {
        List<MatchData.Participant> participants = new ArrayList<>();
        if (participantsNode != null && participantsNode.isArray()) {
            for (JsonNode p : participantsNode) {
                participants.add(MatchData.Participant.builder()
                        .championId(p.path("championId").asInt())
                        .teamId(p.path("teamId").asInt())
                        .win(p.path("win").asBoolean())
                        .kills(p.path("kills").asInt())
                        .deaths(p.path("deaths").asInt())
                        .assists(p.path("assists").asInt())
                        .teamPosition(p.path("teamPosition").asText("NONE"))
                        .lane(p.path("lane").asText("NONE"))
                        .role(p.path("role").asText("NONE"))
                        .totalDamageDealt(p.path("totalDamageDealtToChampions").asInt())
                        .totalDamageTaken(p.path("totalDamageTaken").asInt())
                        .goldEarned(p.path("goldEarned").asInt())
                        .level(p.path("champLevel").asInt())
                        // 아이템 슬롯 정보 (item0 ~ item5)
                        .item0(p.path("item0").asInt(0))
                        .item1(p.path("item1").asInt(0))
                        .item2(p.path("item2").asInt(0))
                        .item3(p.path("item3").asInt(0))
                        .item4(p.path("item4").asInt(0))
                        .item5(p.path("item5").asInt(0))
                        .build());
            }
        }
        return participants;
    }

    // [메인 스케줄러]
    @Scheduled(fixedDelay = 120000)
    public void continuousDataCollection() {
        log.info("🔄 [스케줄러] 데이터 수집 시작");
        if (apiKey == null || apiKey.length() < 10) return;

        int requestCount = 0;
        int savedCount = 0;

        try {
            // 1. 유저 목록 갱신 (PUUID 직접 수집)
            if (cachedPuuids.isEmpty()) {
                log.info("📋 유저 목록(PUUID) 갱신 시도...");

                List<String> newPuuids = new ArrayList<>();
                newPuuids.addAll(fetchLeaguePuuids(BASE_URL + "/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5"));
                requestCount++;

                if (requestCount < MAX_API_CALLS_PER_CYCLE) {
                    newPuuids.addAll(fetchLeaguePuuids(BASE_URL + "/lol/league/v4/grandmasterleagues/by-queue/RANKED_SOLO_5x5"));
                    requestCount++;
                }

                cachedPuuids = newPuuids;
                log.info("✅ 유저 목록 갱신 완료 (총 {}명)", cachedPuuids.size());
            }

            if (cachedPuuids.isEmpty()) {
                log.warn("⚠️ 수집할 유저(PUUID)가 없습니다.");
                return;
            }

            Collections.shuffle(cachedPuuids);

            // 2. 수집 루프 (PUUID 바로 사용)
            for (String puuid : cachedPuuids) {
                if (requestCount >= MAX_API_CALLS_PER_CYCLE) break;

                List<String> matchIds = getMatchIdsByPuuid(puuid, 0, MAX_MATCHES_PER_PLAYER);
                requestCount++;

                for (String matchId : matchIds) {
                    if (requestCount >= MAX_API_CALLS_PER_CYCLE) break;

                    if (!matchRepository.existsById(matchId)) {
                        MatchData data = getMatchDataByMatchId(matchId);
                        requestCount++;
                        if (data != null) {
                            matchRepository.save(data);
                            savedCount++;
                            log.info("💾 [저장] {} (현재 {}개)", matchId, savedCount);
                        }
                    }
                }
            }
            log.info("✅ 사이클 종료. {}개 저장", savedCount);

        } catch (Exception e) {
            log.error("❌ 스케줄러 오류: {}", e.getMessage());
        }
    }

    // 하위 호환용
    public void crawlAndSaveChallengerMatches(int count) { continuousDataCollection(); }
}