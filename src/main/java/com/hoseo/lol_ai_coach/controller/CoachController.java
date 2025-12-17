package com.hoseo.lol_ai_coach.controller;

import com.hoseo.lol_ai_coach.dto.ChampionDto;
import com.hoseo.lol_ai_coach.dto.RecommendationDto;
import com.hoseo.lol_ai_coach.service.AiCoachingService;
import com.hoseo.lol_ai_coach.service.AnalysisService;
import com.hoseo.lol_ai_coach.service.ItemMetadataService;
import com.hoseo.lol_ai_coach.util.ChampionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequiredArgsConstructor
public class CoachController {
    
    private final AnalysisService analysisService;
    private final AiCoachingService aiCoachingService;
    private final ChampionUtil championUtil;
    private final ItemMetadataService itemMetadataService;
    // TODO: 향후 Riot Data Dragon item.json을 사용하는 ItemUtil로 분리 가능
    
    /**
     * 메인 페이지 (입력 화면)
     */
    @GetMapping("/")
    public String index(Model model) {
        // 모든 챔피언 목록을 ChampionDto 리스트로 전달
        List<ChampionDto> champions = championUtil.getAllChampions();
        String ddragonVersion = championUtil.getDdragonVersion();
        model.addAttribute("champions", champions);
        model.addAttribute("ddragonVersion", ddragonVersion);
        return "index";
    }
    
    /**
     * 챔피언 목록 API (JSON)
     */
    @GetMapping("/api/champions")
    @ResponseBody
    public ResponseEntity<List<ChampionDto>> getChampions() {
        return ResponseEntity.ok(championUtil.getAllChampions());
    }
    
    /**
     * 챔피언 추천 요청 처리
     */
    @PostMapping("/recommend")
    public String recommend(
            @RequestParam("myChampionPool") String myChampionPoolStr,
            @RequestParam("enemyChampionId") Integer enemyChampionId,
            @RequestParam("myPosition") String myPosition,
            Model model) {
        
        try {
            // 챔피언 풀 문자열을 리스트로 변환 (쉼표로 구분)
            List<Integer> myChampionPool = Arrays.stream(myChampionPoolStr.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toList());
            
            log.info("추천 요청 - 라인: {}, 내 챔피언 풀: {}, 상대 챔피언: {}", myPosition, myChampionPool, enemyChampionId);
            
            // 모든 챔피언 풀에 대한 결과 계산
            Map<Integer, AnalysisService.RecommendationResult> allResults = new LinkedHashMap<>();
            
            for (Integer myChampionId : myChampionPool) {
                List<Integer> singlePool = Collections.singletonList(myChampionId);
                AnalysisService.RecommendationResult result = analysisService.recommendChampion(
                    singlePool, enemyChampionId, myPosition);
                
                // result는 이제 항상 null이 아닌 객체를 반환 (totalGames=0일 수 있음)
                allResults.put(myChampionId, result);
            }
            
            // allResults는 항상 비어있지 않음 (최소한 totalGames=0인 결과 포함)
            if (!allResults.isEmpty()) {
                // 전체 데이터베이스의 총 게임 수 조회 (표본 정보용)
                int totalMatchCount = analysisService.getTotalMatchCount();
                String sampleInfo = String.format("표본: 챌린저/그랜드마스터/마스터 구간 총 %d게임 분석", totalMatchCount);
                
                // 가장 승률이 높은 챔피언 찾기
                Optional<Map.Entry<Integer, AnalysisService.RecommendationResult>> bestEntry = 
                    allResults.entrySet().stream()
                        .max(Comparator.comparingDouble(entry -> entry.getValue().getWinRate()));
                
                if (bestEntry.isPresent()) {
                    AnalysisService.RecommendationResult bestResult = bestEntry.get().getValue();
                    Integer recommendedChampionId = bestResult.getRecommendedChampionId();

                    // 코어 아이템 이름 문자열 생성 (상위권 유저들이 많이 쓰는 Top N 아이템)
                    String bestCoreItemNames = buildCoreItemNames(bestResult.getCoreItemIds());
                    
                    // AI 코칭 생성
                    String aiCoaching = aiCoachingService.generateCoaching(
                        recommendedChampionId,
                        enemyChampionId,
                        bestResult.getWinRate(),
                        bestResult.getTotalGames(),
                        bestResult.getAverageKills(),
                        bestResult.getAverageDeaths(),
                        bestResult.getAverageAssists(),
                        myPosition,
                        bestCoreItemNames
                    );
                    
                    // RecommendationDto 생성
                    RecommendationDto recommendationDto = RecommendationDto.builder()
                        .championId(recommendedChampionId)
                        .championName(championUtil.getChampionName(recommendedChampionId))
                        .championKey(championUtil.getChampionKey(recommendedChampionId))
                        .winRate(bestResult.getWinRate())
                        .totalGames(bestResult.getTotalGames())
                        .wins(bestResult.getWins())
                        .losses(bestResult.getLosses())
                        .averageKills(bestResult.getAverageKills())
                        .averageDeaths(bestResult.getAverageDeaths())
                        .averageAssists(bestResult.getAverageAssists())
                        .aiCoachingText(aiCoaching != null ? aiCoaching : "AI 코칭을 생성할 수 없습니다.")
                        .sampleInfo(sampleInfo)
                        .build();
                    
                    // 모든 결과를 DTO로 변환
                    List<RecommendationDto> allResultsDto = new ArrayList<>();
                    for (Map.Entry<Integer, AnalysisService.RecommendationResult> entry : allResults.entrySet()) {
                        Integer champId = entry.getKey();
                        AnalysisService.RecommendationResult result = entry.getValue();

                        String coreItemNames = buildCoreItemNames(result.getCoreItemIds());
                        
                        // 각 결과에 대한 AI 코칭 생성
                        String coaching = aiCoachingService.generateCoaching(
                            champId,
                            enemyChampionId,
                            result.getWinRate(),
                            result.getTotalGames(),
                            result.getAverageKills(),
                            result.getAverageDeaths(),
                            result.getAverageAssists(),
                            myPosition,
                            coreItemNames
                        );
                        
                        RecommendationDto dto = RecommendationDto.builder()
                            .championId(champId)
                            .championName(championUtil.getChampionName(champId))
                            .championKey(championUtil.getChampionKey(champId))
                            .winRate(result.getWinRate())
                            .totalGames(result.getTotalGames())
                            .wins(result.getWins())
                            .losses(result.getLosses())
                            .averageKills(result.getAverageKills())
                            .averageDeaths(result.getAverageDeaths())
                            .averageAssists(result.getAverageAssists())
                            .aiCoachingText(coaching != null ? coaching : "AI 코칭을 생성할 수 없습니다.")
                            .sampleInfo(sampleInfo)
                            .build();
                        
                        allResultsDto.add(dto);
                    }
                    
                    // 상대 챔피언 정보도 추가
                    String enemyChampionName = championUtil.getChampionName(enemyChampionId);
                    String enemyChampionKey = championUtil.getChampionKey(enemyChampionId);
                    
                    // Data Dragon 버전 전달
                    String ddragonVersion = championUtil.getDdragonVersion();
                    model.addAttribute("ddragonVersion", ddragonVersion);
                    
                    model.addAttribute("recommendation", recommendationDto);
                    model.addAttribute("allResults", allResultsDto);
                    model.addAttribute("myChampionPool", myChampionPool);
                    model.addAttribute("enemyChampionId", enemyChampionId);
                    model.addAttribute("enemyChampionName", enemyChampionName);
                    model.addAttribute("enemyChampionKey", enemyChampionKey);
                    model.addAttribute("myPosition", myPosition);
                    
                    log.info("추천 완료 - 챔피언 ID: {}, 이름: {}, 승률: {}%", 
                        recommendedChampionId, recommendationDto.getChampionName(), bestResult.getWinRate());
                } else {
                    model.addAttribute("error", "추천 결과를 찾을 수 없습니다.");
                }
            } else {
                model.addAttribute("error", "추천 결과를 찾을 수 없습니다. 데이터가 부족할 수 있습니다.");
                log.warn("추천 결과 없음");
            }
            
        } catch (Exception e) {
            log.error("추천 처리 중 오류 발생", e);
            model.addAttribute("error", "오류가 발생했습니다: " + e.getMessage());
        }
        
        return "result";
    }

    /**
     * 코어 아이템 ID 리스트를 사람이 읽기 좋은 이름 문자열로 변환합니다.
     * ItemMetadataService를 사용하여 Data Dragon API에서 로드한 정확한 한글 이름을 사용합니다.
     * 매핑에 없는 아이템은 "아이템(ID)" 형태로 표기되며, 이후 AI 응답에서 치환됩니다.
     */
    private String buildCoreItemNames(List<Integer> coreItemIds) {
        if (coreItemIds == null || coreItemIds.isEmpty()) {
            // null을 반환하여 AiCoachingService 쪽에서 기본 문구 처리
            return null;
        }

        // ItemMetadataService를 사용하여 아이템 ID를 한글 이름으로 변환
        List<String> itemNames = itemMetadataService.getItemNames(coreItemIds);
        
        // 매핑되지 않은 아이템은 "아이템(ID)" 형태로 추가
        List<String> result = new ArrayList<>(itemNames);
        for (Integer itemId : coreItemIds) {
            if (itemId != null && itemId > 0) {
                String name = itemMetadataService.getItemName(itemId);
                if (name == null || name.isEmpty()) {
                    result.add("아이템(" + itemId + ")");
                }
            }
        }
        
        String joined = result.stream()
                .distinct()
                .collect(Collectors.joining(", "));
        
        return joined.isEmpty() ? null : joined;
    }

    /**
     * 추천 API (REST)
     */
    @PostMapping("/api/recommend")
    @ResponseBody
    public ResponseEntity<?> recommendApi(
            @RequestParam("myChampionPool") String myChampionPoolStr,
            @RequestParam("enemyChampionId") Integer enemyChampionId,
            @RequestParam(value = "myPosition", required = false) String myPosition) {
        
        try {
            List<Integer> myChampionPool = Arrays.stream(myChampionPoolStr.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toList());
            
            AnalysisService.RecommendationResult result = analysisService.recommendChampion(
                myChampionPool, enemyChampionId, myPosition);
            
            if (result != null) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("추천 API 처리 중 오류 발생", e);
            return ResponseEntity.internalServerError()
                .body("오류가 발생했습니다: " + e.getMessage());
        }
    }
}

