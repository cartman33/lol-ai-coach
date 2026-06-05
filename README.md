# 소프트웨어 요구사항 명세서 (SRS)
## LoL AI Coach: Elasticsearch 기반 개인화 밴픽 가이드 서비스

---

## 1. 서론 (Introduction)

### 1.1 목적 (Purpose)

본 문서는 **LoL AI Coach** 시스템의 소프트웨어 요구사항을 명세합니다. 본 시스템은 Riot Games API를 통해 수집한 리그 오브 레전드 전적 데이터를 Elasticsearch에 저장하고, 통계적 분석과 생성형 AI(Gemini 2.0 Flash)를 융합하여 사용자의 챔피언 풀(Pool) 내에서 최적의 카운터 픽을 추천하고 전략을 코칭하는 웹 서비스입니다.

### 1.2 범위 (Scope)

본 시스템의 범위는 다음과 같습니다:

- **데이터 수집**: Riot API를 통한 천상계(Challenger/Grandmaster/Master) 매치 데이터 자동 수집
- **데이터 저장 및 분석**: Elasticsearch 8.11.1을 활용한 대용량 게임 데이터 저장 및 실시간 집계(Aggregation)
- **AI 코칭**: Google Gemini 2.0 Flash API를 활용한 데이터 기반 전략 코칭 생성
- **웹 서비스**: Thymeleaf 기반 반응형 웹 인터페이스를 통한 사용자 상호작용 제공

### 1.3 정의 및 약어 (Definitions and Acronyms)

- **RAG (Retrieval-Augmented Generation)**: 데이터 기반 생성형 AI 응답 생성 기법
- **Tier Cascading**: 챌린저 → 그랜드마스터 → 마스터 순으로 데이터를 순환 수집하는 전략
- **Rate Limit Handling**: API 요청 제한을 준수하기 위한 지연 및 사이클 제한 로직
- **Hybrid Prompting**: 데이터 유무에 따라 다른 프롬프트를 전송하는 하이브리드 응답 시스템
- **Data Dragon**: Riot Games의 공식 게임 데이터 CDN 서비스
- **PUUID**: Riot API에서 사용하는 플레이어 고유 식별자

### 1.4 참고 자료 (References)

- Riot Games API Documentation: https://developer.riotgames.com/
- Google Gemini API Documentation: https://ai.google.dev/
- Elasticsearch 8.11.1 Documentation: https://www.elastic.co/guide/en/elasticsearch/reference/8.11/
- Spring Boot 3.5.7 Documentation: https://spring.io/projects/spring-boot

---

## 2. 시스템 아키텍처 (System Architecture)

### 2.1 기술 스택 (Technology Stack)

| 구분 | 기술 (Version) | 용도 |
| :--- | :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.5.7 | 서버 애플리케이션 프레임워크 |
| **Database** | Elasticsearch 8.11.1 | 대용량 게임 데이터 저장 및 실시간 집계 |
| **Infrastructure** | Docker & Docker Compose | Elasticsearch, Kibana 컨테이너화 및 배포 |
| **AI Service** | Google Gemini 2.0 Flash | 생성형 AI 기반 전략 코칭 생성 |
| **Frontend** | Thymeleaf, Bootstrap 5.3.2 | 서버 사이드 렌더링 및 반응형 UI |
| **Build Tool** | Gradle | 의존성 관리 및 빌드 자동화 |

### 2.2 시스템 아키텍처 개요

```
┌─────────────────────────────────────────────────────────────┐
│                    사용자 (Web Browser)                      │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│              CoachController (Spring MVC)                     │
│              - GET / (메인 페이지)                            │
│              - POST /recommend (추천 요청)                    │
└──────────────┬───────────────────────────┬──────────────────┘
               │                           │
               ▼                           ▼
┌──────────────────────────┐  ┌──────────────────────────────┐
│   AnalysisService        │  │   AiCoachingService           │
│   - 승률 계산            │  │   - Gemini API 연동          │
│   - Elasticsearch 쿼리   │  │   - Hybrid Prompting         │
└──────────┬───────────────┘  └──────────────────────────────┘
           │
           ▼
┌─────────────────────────────────────────────────────────────┐
│              MatchRepository (Elasticsearch)                 │
│              - Index: matches                                │
│              - Document: MatchData                           │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│              RiotCrawlerService (@Scheduled)                  │
│              - 2분 주기 자동 수집                            │
│              - Tier Cascading 로직                          │
│              - Rate Limit Handling                           │
└──────────────┬──────────────────────────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────────────────────────┐
│              Riot Games API                                   │
│              - League API (챌린저/그랜드마스터)               │
│              - Match API (매치 상세 정보)                     │
└─────────────────────────────────────────────────────────────┘
```

### 2.3 데이터 파이프라인 (Data Pipeline)

1. **수집 단계**: `RiotCrawlerService.continuousDataCollection()` 메서드가 `@Scheduled(fixedDelay = 120000)` 어노테이션을 통해 2분(120,000ms)마다 자동 실행
2. **저장 단계**: 수집된 매치 데이터를 `MatchRepository`를 통해 Elasticsearch의 `matches` 인덱스에 저장
3. **분석 단계**: `AnalysisService`가 Elasticsearch 쿼리를 통해 특정 챔피언 매치업 승률 계산
4. **AI 생성 단계**: `AiCoachingService`가 분석 결과를 기반으로 Gemini API를 호출하여 전략 코칭 생성

### 2.4 AI 파이프라인 (AI Pipeline)

1. **데이터 기반 분석**: `AnalysisService`가 Elasticsearch에서 승률, KDA 등 통계 계산
2. **Hybrid Prompting**: 데이터 유무(`totalGames == 0`)에 따라 다른 프롬프트 전송
   - 데이터 있음: 승률 기반 분석 프롬프트
   - 데이터 없음: 일반 공략 지식 기반 프롬프트
3. **AI 응답 생성**: Google Gemini 2.0 Flash 모델이 한국어로 3줄 요약 전략 생성
4. **사용자 뷰**: Thymeleaf 템플릿을 통해 멀티 탭 결과 화면 제공

---

## 3. 기능적 요구사항 (Functional Requirements)

### 3.1 데이터 수집 (Data Collection)

#### 3.1.1 자동 스케줄링
- **FR-1.1**: 시스템은 `@Scheduled(fixedDelay = 120000)` 어노테이션을 사용하여 서버 가동 중 **2분(120초)마다** 자동으로 데이터 수집을 수행해야 한다.
- **구현 위치**: `RiotCrawlerService.continuousDataCollection()`
- **코드 참조**:
```200:201:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/RiotCrawlerService.java
    @Scheduled(fixedDelay = 120000)
    public void continuousDataCollection() {
```

#### 3.1.2 API Rate Limit 준수
- **FR-1.2**: 시스템은 Riot API의 Rate Limit을 준수하기 위해 다음 규칙을 적용해야 한다:
  - 사이클당 최대 API 호출 횟수: **80회** (`MAX_API_CALLS_PER_CYCLE = 80`)
  - 각 API 호출 간 최소 지연 시간: **1,200ms** (`RATE_LIMIT_DELAY_MS = 1200`)
- **구현 위치**: `RiotCrawlerService`
- **코드 참조**:
```33:35:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/RiotCrawlerService.java
    private static final int RATE_LIMIT_DELAY_MS = 1200;
    private static final int MAX_MATCHES_PER_PLAYER = 20;
    private static final int MAX_API_CALLS_PER_CYCLE = 80;
```

#### 3.1.3 Tier Cascading 수집 로직
- **FR-1.3**: 시스템은 다음 순서로 티어별 데이터를 순환 수집해야 한다:
  1. **챌린저 (Challenger)**: `/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5`
  2. **그랜드마스터 (Grandmaster)**: `/lol/league/v4/grandmasterleagues/by-queue/RANKED_SOLO_5x5`
  3. Rate Limit 여유가 있을 경우 마스터 티어도 수집 가능
- **구현 위치**: `RiotCrawlerService.fetchLeaguePuuids()`
- **코드 참조**:
```213:220:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/RiotCrawlerService.java
                List<String> newPuuids = new ArrayList<>();
                newPuuids.addAll(fetchLeaguePuuids(BASE_URL + "/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5"));
                requestCount++;

                if (requestCount < MAX_API_CALLS_PER_CYCLE) {
                    newPuuids.addAll(fetchLeaguePuuids(BASE_URL + "/lol/league/v4/grandmasterleagues/by-queue/RANKED_SOLO_5x5"));
                    requestCount++;
                }
```

#### 3.1.4 중복 데이터 방지
- **FR-1.4**: 시스템은 동일한 매치 ID가 이미 Elasticsearch에 저장되어 있는지 확인한 후, 존재하지 않는 경우에만 저장해야 한다.
- **구현 위치**: `RiotCrawlerService.continuousDataCollection()`
- **코드 참조**:
```243:251:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/RiotCrawlerService.java
                    if (!matchRepository.existsById(matchId)) {
                        MatchData data = getMatchDataByMatchId(matchId);
                        requestCount++;
                        if (data != null) {
                            matchRepository.save(data);
                            savedCount++;
                            log.info("💾 [저장] {} (현재 {}개)", matchId, savedCount);
                        }
                    }
```

#### 3.1.5 PUUID 기반 수집
- **FR-1.5**: 시스템은 리그 정보에서 직접 PUUID를 추출하여 사용하며, 필요 시 `summonerId`를 `PUUID`로 변환하는 로직을 포함해야 한다.
- **구현 위치**: `RiotCrawlerService.fetchLeaguePuuids()`, `RiotCrawlerService.getPuuidBySummonerId()`

### 3.2 데이터 분석 (Data Analysis)

#### 3.2.1 챔피언 매치업 승률 계산
- **FR-2.1**: 시스템은 Elasticsearch 쿼리를 통해 특정 챔피언 매치업의 승률을 계산해야 한다.
- **계산 방식**:
  - 내 챔피언 풀의 각 챔피언에 대해 상대 챔피언과의 매치업 승률 계산
  - 동일 포지션(`teamPosition`) 필터링 적용
  - 같은 팀(`teamId`)인 경우 제외
  - 승률 = (승리 횟수 / 총 게임 수) × 100
- **구현 위치**: `AnalysisService.calculateWinRate()`, `AnalysisService.calculateWinRateFromHits()`
- **코드 참조**:
```125:148:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AnalysisService.java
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
```

#### 3.2.2 포지션 필터링
- **FR-2.2**: 시스템은 `teamPosition` 필드를 기반으로 동일 포지션 매치업만 필터링해야 한다.
- **지원 포지션**: TOP, JUNGLE, MIDDLE, BOTTOM, UTILITY
- **구현 위치**: `AnalysisService.matchesPositionFilter()`
- **코드 참조**:
```253:263:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AnalysisService.java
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
```

#### 3.2.3 데이터 부족 시 예외 처리
- **FR-2.3**: 시스템은 매치 데이터가 0건인 경우 예외를 발생시키지 않고, `totalGames=0`인 `RecommendationResult` 객체를 반환해야 한다.
- **기본값**: 승률 0.0%, 첫 번째 챔피언을 기본 추천 챔피언으로 설정
- **구현 위치**: `AnalysisService.recommendChampion()`
- **코드 참조**:
```73:88:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AnalysisService.java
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
                    .build();
        }
```

#### 3.2.4 KDA 통계 계산
- **FR-2.4**: 시스템은 승률 외에도 평균 Kills, Deaths, Assists를 계산하여 제공해야 한다.
- **구현 위치**: `AnalysisService.calculateWinRateFromHits()`

### 3.3 AI 전략 코칭 (AI Coaching)

#### 3.3.1 Hybrid Prompting
- **FR-3.1**: 시스템은 데이터 유무에 따라 다른 프롬프트를 Gemini API에 전송해야 한다:
  - **데이터 있음** (`totalGames > 0`): 승률 기반 분석 프롬프트
    - 형식: "롤(LoL) 전략 분석.\n[포지션 정보]\n데이터: 승률 %.1f%% (표본 %d게임)\n위 데이터를 참고하여 다음을 한국어로 3줄 요약해줘:\n1. 승률 기반 분석\n2. 아이템 빌드\n3. 운영 팁"
  - **데이터 없음** (`totalGames == 0`): 일반 공략 지식 기반 프롬프트
    - 형식: "롤(LoL) 전략 가이드.\n[포지션 정보]\n통계 데이터가 부족함. 너의 지식을 바탕으로 다음을 한국어로 3줄 요약해줘:\n1. 라인전 팁\n2. 추천 아이템\n3. 주의할 점"
- **구현 위치**: `AiCoachingService.generateCoaching()`
- **코드 참조**:
```54:76:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AiCoachingService.java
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
```

#### 3.3.2 Google Gemini API 연동
- **FR-3.2**: 시스템은 Google Gemini 2.0 Flash 모델을 사용하여 AI 코칭을 생성해야 한다.
- **API 엔드포인트**: `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent`
- **통신 방식**: `HttpURLConnection`을 사용한 POST 요청
- **타임아웃**: 연결 타임아웃 10초, 읽기 타임아웃 10초
- **구현 위치**: `AiCoachingService.generateCoaching()`
- **코드 참조**:
```32:33:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AiCoachingService.java
    // 사용자님 목록에 확실히 존재하는 'gemini-2.0-flash' 모델 사용
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent";
```

#### 3.3.3 안정적 통신 및 에러 처리
- **FR-3.3**: 시스템은 API 오류 발생 시 서비스 중단 없이 에러 메시지를 로그 처리하고 사용자에게 안내해야 한다.
- **에러 응답 처리**: HTTP 상태 코드가 200이 아닌 경우 에러 스트림을 읽어 사용자에게 표시
- **구현 위치**: `AiCoachingService.generateCoaching()`
- **코드 참조**:
```124:137:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/service/AiCoachingService.java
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
```

### 3.4 챔피언 데이터 관리 (Champion Data Management)

#### 3.4.1 Data Dragon 동적 로딩
- **FR-4.1**: 시스템은 애플리케이션 시작 시 Riot Data Dragon API에서 챔피언 데이터를 동적으로 로딩해야 한다.
- **API 엔드포인트**: `https://ddragon.leagueoflegends.com/cdn/{version}/data/ko_KR/champion.json`
- **버전 관리**: `application.properties`의 `riot.ddragon.version` 속성으로 관리 (기본값: 14.23.1)
- **구현 위치**: `ChampionUtil.loadChampionsFromApi()`
- **코드 참조**:
```36:83:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/util/ChampionUtil.java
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
```

#### 3.4.2 신규 챔피언 수동 보정
- **FR-4.2**: 시스템은 Data Dragon API에 누락되거나 잘못된 신규 챔피언(자헨, 유나라, 멜 등)을 수동으로 보정할 수 있어야 한다.
- **보정 대상**: 크산테(897), 암베사(799), 오로라(893), 스몰더(901), 흐웨이(910) 등
- **구현 위치**: `ChampionUtil.applyManualOverrides()`
- **코드 참조**:
```104:135:lol-ai-coach/src/main/java/com/hoseo/lol_ai_coach/util/ChampionUtil.java
    private void applyManualOverrides() {
        log.info("🔧 수동 보정 적용 중...");
        
        // 크산테 (K'Sante): ID 897
        overrideChampion(897, "KSante", "크산테");
        
        // 자헨 (Zaahen): 2025년 11월 신규 - ID 확인 필요 (일단 주석 처리)
        // overrideChampion(XXX, "Zaahen", "자헨");
        
        // 유나라 (Yunara): 2025년 7월 - ID 확인 필요 (일단 주석 처리)
        // overrideChampion(XXX, "Yunara", "유나라");
        
        // 멜 (Mel): 2025년 1월 - ID 확인 필요 (일단 주석 처리)
        // overrideChampion(XXX, "Mel", "멜");
        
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
```

#### 3.4.3 폴백 데이터 로딩
- **FR-4.3**: 시스템은 Data Dragon API 호출 실패 시 최소한의 기본 데이터를 로드하여 서비스 중단을 방지해야 한다.
- **구현 위치**: `ChampionUtil.loadFallbackData()`

### 3.5 사용자 인터페이스 (UI/UX)

#### 3.5.1 챔피언 이미지 선택
- **FR-5.1**: 시스템은 Riot Data Dragon CDN을 활용하여 챔피언 이미지를 실시간으로 로딩해야 한다.
- **이미지 URL 형식**: `https://ddragon.leagueoflegends.com/cdn/{version}/img/champion/{championKey}.png`
- **구현 위치**: `index.html`, `result.html` (Thymeleaf 템플릿)

#### 3.5.2 포지션 필터링 UI
- **FR-5.2**: 시스템은 사용자가 TOP, JUNGLE, MIDDLE, BOTTOM, UTILITY 중 하나를 선택할 수 있는 UI를 제공해야 한다.
- **구현 위치**: `index.html` (포지션 선택 버튼)

#### 3.5.3 멀티 탭 결과 화면
- **FR-5.3**: 시스템은 사용자의 챔피언 풀 내 모든 챔피언에 대한 결과를 탭 형태로 표시해야 한다.
- **표시 정보**: 승률, 총 게임 수, 승/패, 평균 KDA, AI 코칭 텍스트
- **구현 위치**: `result.html` (챔피언 탭 메뉴 및 탭 콘텐츠)

#### 3.5.4 데이터 부족 시 안내
- **FR-5.4**: 시스템은 데이터가 0건인 경우 "데이터 수집 중" 배지를 표시하고, AI 코칭은 일반 공략으로 제공해야 한다.
- **구현 위치**: `result.html`
- **코드 참조**:
```334:348:lol-ai-coach/src/main/resources/templates/result.html
                    <!-- 데이터 없을 때: 수집 중 배지 -->
                    <div class="stats-container" th:if="${dto.totalGames == 0}">
                        <div class="alert alert-info" role="alert" style="text-align: center; padding: 2rem; border-radius: 15px;">
                            <h4 class="alert-heading">
                                <i class="bi bi-hourglass-split"></i> 📉 데이터 수집 중
                            </h4>
                            <p style="font-size: 1.1rem; margin-top: 1rem;">
                                현재 매치 데이터를 수집 중입니다.<br>
                                <strong>잠시 후 다시 시도하면 데이터가 쌓여있을 수 있습니다.</strong>
                            </p>
                            <hr>
                            <p class="mb-0" style="font-size: 0.9rem; color: #6c757d;">
                                서버가 2분마다 자동으로 고티어 게임 데이터를 수집하고 있습니다.
                            </p>
                        </div>
                    </div>
```

---

## 4. 비기능적 요구사항 (Non-Functional Requirements)

### 4.1 신뢰성 (Reliability)

#### 4.1.1 Safe Parsing
- **NFR-1.1**: 시스템은 API 응답 파싱 중 예외가 발생해도 서비스가 중단되지 않도록 try-catch 블록으로 안전하게 처리해야 한다.
- **구현 위치**: 모든 API 호출 메서드 (`RiotCrawlerService`, `AiCoachingService`, `ChampionUtil`)

#### 4.1.2 중복 데이터 방지
- **NFR-1.2**: 시스템은 동일한 매치 ID가 중복 저장되지 않도록 `matchRepository.existsById()`를 통해 사전 검증해야 한다.

#### 4.1.3 폴백 메커니즘
- **NFR-1.3**: 시스템은 Data Dragon API 호출 실패 시 최소한의 기본 데이터를 로드하여 서비스 지속성을 보장해야 한다.

### 4.2 성능 (Performance)

#### 4.2.1 Elasticsearch 고속 검색
- **NFR-2.1**: 시스템은 Elasticsearch의 인덱싱 및 집계 기능을 활용하여 대용량 데이터에서도 빠른 검색 성능을 제공해야 한다.
- **최대 결과 수**: 쿼리당 최대 10,000건 (`query.setMaxResults(10000)`)

#### 4.2.2 CDN을 이용한 이미지 로딩 최적화
- **NFR-2.2**: 시스템은 챔피언 이미지를 서버에 저장하지 않고 Riot Data Dragon CDN을 직접 참조하여 서버 부하를 감소시켜야 한다.

#### 4.2.3 API Rate Limit 준수
- **NFR-2.3**: 시스템은 Riot API의 Rate Limit을 준수하기 위해 사이클당 최대 80회 호출 제한과 1.2초 지연을 적용해야 한다.

### 4.3 유지보수성 (Maintainability)

#### 4.3.1 설정 파일 기반 관리
- **NFR-3.1**: 시스템은 API 키 및 버전 정보를 `application.properties` 파일에서 관리하여 코드 수정 없이 설정 변경이 가능해야 한다.
- **관리 항목**:
  - `riot.api.key`: Riot Games API 키
  - `gemini.api.key`: Google Gemini API 키
  - `riot.ddragon.version`: Data Dragon 버전 (기본값: 14.23.1)
- **코드 참조**:
```14:25:lol-ai-coach/src/main/resources/application.properties
# 4. Riot API 키 설정
riot.api.key=RGAPI-0d4274d4-d51d-47ed-af2b-d9048d1e6ff7

# 5. Google Gemini API ? ?? (???)
gemini.api.key=AIzaSyAH4S8w_vm4glerPwG14y38XsDoYzmjRiM

# Thymeleaf ?? (?? ??)
spring.thymeleaf.prefix=classpath:/templates/
spring.thymeleaf.suffix=.html
spring.thymeleaf.cache=false

# Riot Data Dragon 버전 설정
riot.ddragon.version=14.23.1
```

#### 4.3.2 로깅
- **NFR-3.2**: 시스템은 주요 작업(데이터 수집, 저장, 분석, AI 호출)에 대해 적절한 로그를 남겨 디버깅 및 모니터링을 용이하게 해야 한다.
- **로깅 프레임워크**: SLF4J + Logback (Spring Boot 기본)

### 4.4 확장성 (Scalability)

#### 4.4.1 Docker 기반 배포
- **NFR-4.1**: 시스템은 Docker Compose를 통해 Elasticsearch와 Kibana를 컨테이너화하여 배포 및 확장이 용이해야 한다.
- **구현 위치**: `docker-compose.yml`
- **코드 참조**:
```1:34:lol-ai-coach/docker-compose.yml
version: '3.8'

services:
  es:
    image: docker.elastic.co/elasticsearch/elasticsearch:8.11.1
    container_name: es-container
    environment:
      - node.name=es01
      - cluster.name=es-docker-cluster
      - discovery.type=single-node
      - bootstrap.memory_lock=true
      - "ES_JAVA_OPTS=-Xms512m -Xmx512m"
      - xpack.security.enabled=false
    ulimits:
      memlock:
        soft: -1
        hard: -1
    ports:
      - "9200:9200"
    volumes:
      - es-data:/usr/share/elasticsearch/data

  kibana:
    image: docker.elastic.co/kibana/kibana:8.11.1
    container_name: kibana-container
    ports:
      - "5601:5601"
    environment:
      - ELASTICSEARCH_HOSTS=http://es:9200
    depends_on:
      - es

volumes:
  es-data:
```

#### 4.4.2 데이터 영구 저장
- **NFR-4.2**: 시스템은 Docker Volume을 통해 Elasticsearch 데이터를 영구 저장하여 컨테이너 재시작 시에도 데이터가 유지되도록 해야 한다.

---

## 5. 수익화 모델 (Business Model)

### 5.1 배너 광고
- **BM-1**: 시스템은 웹 페이지 하단 및 측면에 배너 광고를 표시하여 광고 수익을 창출할 수 있다.

### 5.2 프리미엄 AI 분석
- **BM-2**: 시스템은 유료 구독 모델을 도입하여 다음 기능을 제공할 수 있다:
  - **무료 버전**: 기본 승률 분석 및 AI 코칭
  - **프리미엄 버전**: 프로게이머의 라인전 팁, 상세 아이템 빌드, 실시간 밴픽 추천 등 고급 기능
- **구현 방안**: 사용자 인증 시스템 추가, 구독 상태에 따른 기능 제한 로직 구현

---

## 6. 제약사항 및 가정 (Constraints and Assumptions)

### 6.1 제약사항
- **CON-1**: Riot API 키는 24시간마다 만료되므로, 정기적인 재발급 프로세스가 필요하다.
- **CON-2**: Riot API의 Rate Limit으로 인해 사이클당 최대 80회 호출 제한이 있다.
- **CON-3**: 초기 데이터 수집 시 특정 매치업 데이터가 부족할 수 있다 (Cold Start Problem).

### 6.2 가정
- **ASM-1**: 사용자는 정확한 챔피언 ID와 포지션을 입력한다고 가정한다.
- **ASM-2**: Elasticsearch 서버는 항상 가동 중이며 접근 가능하다고 가정한다.
- **ASM-3**: Google Gemini API는 정상적으로 응답하며, API 키는 유효하다고 가정한다.

---

## 7. 용어집 (Glossary)

- **Tier Cascading**: 챌린저 → 그랜드마스터 → 마스터 순으로 데이터를 순환 수집하는 전략
- **Hybrid Prompting**: 데이터 유무에 따라 다른 프롬프트를 전송하는 하이브리드 응답 시스템
- **Rate Limit Handling**: API 요청 제한을 준수하기 위한 지연 및 사이클 제한 로직
- **Safe Parsing**: 예외 발생 시에도 서비스가 중단되지 않도록 안전하게 파싱하는 기법
- **Cold Start Problem**: 초기 데이터 수집 시 특정 매치업 데이터가 부족한 문제

---

## 8. 변경 이력 (Revision History)

| 버전 | 날짜 | 작성자 | 변경 내용 |
| :--- | :--- | :--- | :--- |
| 1.0 | 2025-01-XX | 개발팀 | 초기 SRS 문서 작성 |

---

**문서 끝**

