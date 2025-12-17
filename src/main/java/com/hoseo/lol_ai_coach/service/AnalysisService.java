package com.hoseo.lol_ai_coach.service;

import com.hoseo.lol_ai_coach.entity.MatchData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final ElasticsearchOperations elasticsearchOperations;

    /**
     * 내 챔피언 풀 중에서 상대 챔피언에 대한 승률이 가장 높은 챔피언을 추천합니다.
     * 절대 규칙: 오직 Elasticsearch에 저장된 실제 데이터만을 기반으로 계산합니다.
     * 데이터가 없으면 totalGames=0인 RecommendationResult를 반환합니다. 절대 에러를 내지 않습니다.
     *
     * @param myChampionPool 내 챔피언 풀 (챔피언 ID 리스트)
     * @param enemyChampionId 상대 챔피언 ID
     * @return 추천 결과 (챔피언 ID, 승률, 게임 수 등). 데이터가 없으면 totalGames=0인 객체 반환
     */
    public RecommendationResult recommendChampion(List<Integer> myChampionPool,
                                                  Integer enemyChampionId,
                                                  String myPosition) {
        if (myChampionPool == null || myChampionPool.isEmpty()) {
            log.warn("챔피언 풀이 비어있습니다.");
            return RecommendationResult.builder()
                    .recommendedChampionId(null)
                    .winRate(0.0)
                    .totalGames(0)
                    .wins(0)
                    .losses(0)
                    .averageKills(0.0)
                    .averageDeaths(0.0)
                    .averageAssists(0.0)
                    .coreItemIds(Collections.emptyList())
                    .build();
        }

        if (enemyChampionId == null) {
            log.warn("상대 챔피언 ID가 없습니다.");
            return RecommendationResult.builder()
                    .recommendedChampionId(null)
                    .winRate(0.0)
                    .totalGames(0)
                    .wins(0)
                    .losses(0)
                    .averageKills(0.0)
                    .averageDeaths(0.0)
                    .averageAssists(0.0)
                    .coreItemIds(Collections.emptyList())
                    .build();
        }

        Map<Integer, ChampionStats> statsMap = new HashMap<>();
        String normalizedPosition = normalizePosition(myPosition);

        // 각 챔피언에 대해 승률 계산 (실제 데이터만 사용)
        for (Integer myChampionId : myChampionPool) {
            ChampionStats stats = calculateWinRate(myChampionId, enemyChampionId, normalizedPosition);
            if (stats != null && stats.getTotalGames() > 0) {
                statsMap.put(myChampionId, stats);
            }
        }

        // 데이터가 없으면 totalGames=0인 객체 반환 (에러 방지)
        if (statsMap.isEmpty()) {
            log.info("매치 데이터가 없습니다. totalGames=0인 결과를 반환합니다.");
            // 첫 번째 챔피언을 기본값으로 사용 (UI 표시용)
            Integer firstChampionId = myChampionPool.get(0);
            return RecommendationResult.builder()
                    .recommendedChampionId(firstChampionId)
                    .winRate(0.0)
                    .totalGames(0)
                    .wins(0)
                    .losses(0)
                    .averageKills(0.0)
                    .averageDeaths(0.0)
                    .averageAssists(0.0)
                    .coreItemIds(Collections.emptyList())
                    .build();
        }

        // 승률이 가장 높은 챔피언 찾기
        Optional<Map.Entry<Integer, ChampionStats>> bestEntry = statsMap.entrySet().stream()
            .max(Comparator.comparingDouble(entry -> entry.getValue().getWinRate()));

        if (bestEntry.isPresent()) {
            Map.Entry<Integer, ChampionStats> entry = bestEntry.get();
            return RecommendationResult.builder()
                .recommendedChampionId(entry.getKey())
                .winRate(entry.getValue().getWinRate())
                .totalGames(entry.getValue().getTotalGames())
                .wins(entry.getValue().getWins())
                .losses(entry.getValue().getLosses())
                .averageKills(entry.getValue().getAverageKills())
                .averageDeaths(entry.getValue().getAverageDeaths())
                .averageAssists(entry.getValue().getAverageAssists())
                .coreItemIds(entry.getValue().getCoreItemIds() != null ? entry.getValue().getCoreItemIds() : Collections.emptyList())
                .build();
        }

        // 예외 상황: 첫 번째 챔피언을 기본값으로 반환
        Integer firstChampionId = myChampionPool.get(0);
        return RecommendationResult.builder()
                .recommendedChampionId(firstChampionId)
                .winRate(0.0)
                .totalGames(0)
                .wins(0)
                .losses(0)
                .averageKills(0.0)
                .averageDeaths(0.0)
                .averageAssists(0.0)
                .coreItemIds(Collections.emptyList())
                .build();
    }

    /**
     * 특정 챔피언 매치업의 승률을 계산합니다.
     */
    private ChampionStats calculateWinRate(Integer myChampionId,
                                           Integer enemyChampionId,
                                           String myPosition) {
        // Spring Data Elasticsearch 5.x의 Criteria와 CriteriaQuery를 사용
        // nested 필드에 대한 쿼리는 복잡하므로, 모든 매치를 가져온 후 Java에서 필터링

        try {
            // Criteria를 사용하여 쿼리 생성
            // nested 필드에 대한 직접적인 쿼리는 복잡하므로,
            // 모든 매치를 가져온 후 Java에서 필터링하는 방식 사용
            Criteria criteria = Criteria.where("matchId").exists();

            // CriteriaQuery 생성 및 최대 결과 수 설정
            CriteriaQuery query = new CriteriaQuery(criteria);
            query.setMaxResults(10000);

            SearchHits<MatchData> searchHits = elasticsearchOperations.search(query, MatchData.class);

            return calculateWinRateFromHits(searchHits, myChampionId, enemyChampionId, myPosition);
        } catch (Exception e) {
            log.error("승률 계산 중 오류 발생: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * SearchHits에서 승률을 계산합니다.
     */
    private ChampionStats calculateWinRateFromHits(SearchHits<MatchData> searchHits,
                                                   Integer myChampionId,
                                                   Integer enemyChampionId,
                                                   String myPosition) {
        int totalGames = 0;
        int wins = 0;
        double totalKills = 0;
        double totalDeaths = 0;
        double totalAssists = 0;

        // 승리한 게임에서 사용된 아이템(item0 ~ item5)의 빈도 수 집계 (코어 아이템 분석용)
        Map<Integer, Integer> itemFrequency = new HashMap<>();

        for (SearchHit<MatchData> hit : searchHits) {
            MatchData match = hit.getContent();
            if (match.getParticipants() == null) {
                continue;
            }

            // 내 챔피언과 상대 챔피언이 모두 있는지 확인
            boolean hasMyChampion = false;
            boolean hasEnemyChampion = false;
            Integer myTeamId = null;
            Integer enemyTeamId = null;
            MatchData.Participant myParticipant = null;
            MatchData.Participant enemyParticipant = null;

            for (MatchData.Participant p : match.getParticipants()) {
                if (p.getChampionId().equals(myChampionId)) {
                    hasMyChampion = true;
                    myTeamId = p.getTeamId();
                    myParticipant = p;
                }
                if (p.getChampionId().equals(enemyChampionId)) {
                    hasEnemyChampion = true;
                    enemyTeamId = p.getTeamId();
                    enemyParticipant = p;
                }
            }

            // 두 챔피언이 모두 없으면 스킵
            if (!hasMyChampion || !hasEnemyChampion) {
                continue;
            }

            // teamPosition 기반 매치업 필터링: 내 포지션과 상대방 포지션이 모두 일치해야 함
            // 예: 내 포지션이 "TOP"이면 상대방도 "TOP"이어야 함 (getLane() 대신 getTeamPosition() 사용)
            if (!matchesPositionFilter(myParticipant, myPosition)
                || !matchesPositionFilter(enemyParticipant, myPosition)) {
                continue;
            }

            // 같은 팀이면 스킵
            if (myTeamId != null && enemyTeamId != null && myTeamId.equals(enemyTeamId)) {
                continue;
            }

            // 내 챔피언의 승리 여부 확인
            for (MatchData.Participant p : match.getParticipants()) {
                if (p.getChampionId().equals(myChampionId) && p.getTeamId().equals(myTeamId)) {
                    totalGames++;
                    if (Boolean.TRUE.equals(p.getWin())) {
                        wins++;

                        // 승리한 게임에서 사용된 아이템을 코어 아이템 후보로 집계
                        collectItemsFromParticipant(p, itemFrequency);
                    }
                    totalKills += p.getKills();
                    totalDeaths += p.getDeaths();
                    totalAssists += p.getAssists();
                    break;
                }
            }
        }

        if (totalGames == 0) {
            return null;
        }

        double winRate = (double) wins / totalGames * 100;

        // 아이템 빈도 기반 Top 3 코어 아이템 계산
        List<Integer> coreItemIds = calculateTopCoreItems(itemFrequency, 3);

        return ChampionStats.builder()
            .totalGames(totalGames)
            .wins(wins)
            .losses(totalGames - wins)
            .winRate(winRate)
            .averageKills(totalGames > 0 ? totalKills / totalGames : 0)
            .averageDeaths(totalGames > 0 ? totalDeaths / totalGames : 0)
            .averageAssists(totalGames > 0 ? totalAssists / totalGames : 0)
            .coreItemIds(coreItemIds)
            .build();
    }

    /**
     * 승리한 참가자가 보유한 아이템 슬롯(item0~item5)에서 유효한 아이템 ID만 추출하여 빈도 수를 누적합니다.
     */
    private void collectItemsFromParticipant(MatchData.Participant participant,
                                             Map<Integer, Integer> itemFrequency) {
        if (participant == null || itemFrequency == null) {
            return;
        }

        List<Integer> items = Arrays.asList(
                participant.getItem0(),
                participant.getItem1(),
                participant.getItem2(),
                participant.getItem3(),
                participant.getItem4(),
                participant.getItem5()
        );

        for (Integer itemId : items) {
            if (itemId == null) {
                continue;
            }
            // Riot API에서 0은 "아이템 없음"을 의미하므로 스킵
            if (itemId <= 0) {
                continue;
            }
            itemFrequency.merge(itemId, 1, Integer::sum);
        }
    }

    /**
     * 아이템 빈도 맵에서 상위 N개의 아이템 ID를 추출합니다.
     */
    private List<Integer> calculateTopCoreItems(Map<Integer, Integer> itemFrequency, int limit) {
        if (itemFrequency == null || itemFrequency.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }

        return itemFrequency.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    private String normalizePosition(String myPosition) {
        if (myPosition == null) {
            return null;
        }
        String trimmed = myPosition.trim();
        return trimmed.isEmpty() ? null : trimmed.toUpperCase(Locale.ROOT);
    }

    /**
     * teamPosition 기반 포지션 필터링 (getLane() 대신 getTeamPosition() 사용)
     * @param participant 참가자 정보
     * @param myPosition 선택한 포지션 (예: "TOP", "JUNGLE", "MIDDLE", "BOTTOM", "UTILITY")
     * @return 포지션이 일치하면 true
     */
    private boolean matchesPositionFilter(MatchData.Participant participant, String myPosition) {
        if (participant == null) {
            return false;
        }
        if (myPosition == null || myPosition.isBlank()) {
            return true;
        }
        // teamPosition 필드를 사용하여 포지션 비교 (lane 대신 teamPosition 사용)
        String participantPosition = participant.getTeamPosition();
        return myPosition.equalsIgnoreCase(participantPosition != null ? participantPosition : "");
    }

    /**
     * 전체 데이터베이스에서 수집된 총 게임 수와 티어 정보를 조회합니다.
     *
     * @return 총 게임 수
     */
    public int getTotalMatchCount() {
        try {
            Criteria criteria = Criteria.where("matchId").exists();
            CriteriaQuery query = new CriteriaQuery(criteria);
            query.setMaxResults(10000);

            SearchHits<MatchData> searchHits = elasticsearchOperations.search(query, MatchData.class);
            return (int) searchHits.getTotalHits();
        } catch (Exception e) {
            log.error("총 매치 수 조회 중 오류 발생", e);
            return 0;
        }
    }

    /**
     * 챔피언 통계 정보
     */
    @lombok.Data
    @lombok.Builder
    public static class ChampionStats {
        private int totalGames;
        private int wins;
        private int losses;
        private double winRate;
        private double averageKills;
        private double averageDeaths;
        private double averageAssists;
        // 승리한 상위권 게임에서 가장 많이 사용된 코어 아이템 ID 리스트 (item0~item5 기반 Top N)
        private List<Integer> coreItemIds;
    }

    /**
     * 추천 결과
     */
    @lombok.Data
    @lombok.Builder
    public static class RecommendationResult {
        private Integer recommendedChampionId;
        private double winRate;
        private int totalGames;
        private int wins;
        private int losses;
        private double averageKills;
        private double averageDeaths;
        private double averageAssists;
        private String sampleInfo; // 표본 정보 (예: "챌린저/그랜드마스터/마스터 구간 총 N게임 분석")
        // 추천 챔피언에 대한 코어 아이템 ID 리스트 (ChampionStats.coreItemIds를 그대로 전달)
        private List<Integer> coreItemIds;
    }
}

