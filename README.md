# 🎮 LoL AI Coach

> **Elasticsearch 기반 천상계 매치 데이터 분석 & Google Gemini RAG 기반 개인화 밴픽 가이드 및 실전 전략 코칭 서비스**

---

### 1. 아이템, 문제인식 | 접근 방식 | 어떤 단계를 거치게 되었는지

* **기존 문제 인식**
  * 기존의 리그 오브 레전드 전적 검색 서비스(OP.GG, FOW 등)는 글로벌 전체 통계에 기반한 획일적인 '1티어 챔피언' 목록만을 제시합니다.
  * 플레이어마다 숙련도를 가진 **자신만의 챔피언 풀(Pool)**이 다름에도 불구하고, 현재 상대 라이너를 상대로 내 풀에서 어떤 챔피언을 꺼내는 것이 통계적으로 가장 유리한지 직관적으로 알기 어렵습니다.
  * 또한 단순 승률 수치만 나열될 뿐, 해당 매치업에서 초반 라인전 주도권, 코어 아이템 선택, 후반 한타 운영법 등 **실전에서 즉시 활용할 수 있는 전술 코칭을 제공하지 못하는 한계**가 있었습니다.

* **접근 방식**
  * **천상계(Challenger/Grandmaster) 매치 데이터 실시간 수집 & Elasticsearch 고속 집계**: Riot API를 통해 최상위권 랭크 게임 데이터를 지속 크롤링하고, 대용량 분산 검색엔진(Elasticsearch 8.11.1)에 적재하여 포지션별 1:1 매치업 승률 및 KDA를 실시간 집계합니다.
  * **RAG(검색 증강 생성) 기반 Hybrid Prompting AI 코칭**: Elasticsearch에서 산출된 통계 데이터(승률, 표본 수, KDA)를 **Google Gemini 2.0 Flash** 모델의 프롬프트에 주입(Context Injection)하여 한국어 3줄 요약 맞춤형 전략을 생성합니다. 데이터가 부족한 신규/희귀 매치업의 경우에도 일반 게임 지식 기반 프롬프트로 자동 전환(Fallback)되도록 설계했습니다.

* **어떤 단계를 거치게 되었는지**
  1. **데이터 파이프라인 설계**: Riot API(League/Match API)의 호출 제한을 고려한 스케줄링 크롤러 및 Tier Cascading 수집 구조 설계
  2. **Elasticsearch & Docker 인프라 구축**: Elasticsearch 8.11.1과 Kibana 컨테이너화 및 매치 데이터 인덱싱/집계 환경 구성
  3. **통계 분석 엔진 개발**: Spring Data Elasticsearch를 활용한 포지션(`teamPosition`) 필터링 및 챔피언 매치업 승률/KDA 연산 로직 구현
  4. **Gemini 2.0 Flash AI 연동**: 통계 유무에 따른 동적 Hybrid Prompting 설계 및 실시간 전략 생성 엔진 구현
  5. **반응형 웹 UI 구현**: Riot Data Dragon CDN 연동 챔피언 동적 로딩, 다중 챔피언 풀 선택 및 Thymeleaf 멀티 탭 결과 뷰 완성

---

### 2. 기간

* **2025.01 ~ 2025.02** *(진행 일정에 맞추어 조정 가능)*

---

### 3. 역할

* **1인 개발 (백엔드, 데이터 파이프라인, AI 엔지니어링, 인프라)**
  * Spring Boot 백엔드 애플리케이션 아키텍처 설계 및 구현
  * Riot Games API 연동 및 Elasticsearch 데이터 수집/인덱싱 파이프라인 구축
  * Google Gemini 2.0 Flash 기반 RAG 프롬프트 엔지니어링 및 코칭 서비스 구현
  * Docker Compose 인프라 구성 및 Thymeleaf 기반 반응형 프론트엔드 개발

---

### 4. 기여, 기술적 어려움을 어떻게 해결하였으며, 이때 본인의 기여도

* **Riot API Rate Limit 한계 극복을 위한 Tier Cascading & 지능형 스케줄러 구현**
  * **문제**: 개발용 Riot API 키의 엄격한 호출 제한(초당 20회 / 2분당 100회)으로 인해 데이터 수집 중 `429 Too Many Requests` 에러 및 데이터 유실이 빈번히 발생했습니다.
  * **해결**: 호출 간격 1.2초 지연(`RATE_LIMIT_DELAY_MS = 1200`)과 2분 주기 스케줄링(`@Scheduled(fixedDelay = 120000)`), 사이클당 최대 호출 80회 제한(`MAX_API_CALLS_PER_CYCLE = 80`)을 둔 안정적인 크롤러를 구현했습니다. 또한 챌린저 ➔ 그랜드마스터 ➔ 마스터 순으로 API 잔여량에 따라 순환 수집하는 **Tier Cascading** 기법과 `existsById` 사전 중복 검사를 적용해 무중단 고품질 데이터 수집 파이프라인을 완성했습니다.

* **Cold Start 대응을 위한 RAG 기반 Hybrid Prompting 아키텍처 설계**
  * **문제**: 초기 서비스 가동 시점이나 비인기/신규 챔피언 매치업의 경우 표본 데이터가 부족(`totalGames == 0`)하여 통계 기반 추천이 실패하거나 AI가 잘못된 환각(Hallucination)을 생성할 위험이 있었습니다.
  * **해결**: 데이터 상태에 따라 프롬프트 템플릿을 동적으로 전환하는 **Hybrid Prompting** 로직을 고안했습니다. 표본이 존재할 때는 승률·KDA 통계를 주입하여 구체적 운영 팁을 생성하고, 표본이 없을 때는 LLM 내재 지식을 호출하는 '일반 공략 모드'로 매끄럽게 전환하여 예외 발생 없이 항상 완성도 높은 3줄 요약 코칭을 제공했습니다.

* **Elasticsearch를 활용한 비정규화 대용량 매치 데이터 고속 집계 최적화**
  * **문제**: 단일 매치 문서 안에 10명의 참가자 상세 정보가 중첩(Nested)되어 있어, 라인전 상대만을 정확히 발라내어 승률을 집계하는 데 복잡한 쿼리 오버헤드가 발생했습니다.
  * **해결**: Spring Data Elasticsearch의 `CriteriaQuery`를 통해 매치 데이터를 고속 인출한 후, `teamPosition`(포지션 일치 여부)과 `teamId`(상대 팀 판별)를 메모리 상에서 안전하게 매핑 및 계산하는 하이브리드 집계 방식을 적용하여 수천 건의 매치 속에서도 1초 이내의 빠른 추천 응답 속도를 확보했습니다.

* **Data Dragon CDN 동적 연동 및 무중단 수동 보정(Fallback/Override) 시스템 구축**
  * **문제**: LoL 패치마다 챔피언 ID와 이미지 URL이 변경되며, 신규 챔피언 출시 시 CDN 데이터 누락으로 인해 프론트엔드 이미지가 깨지거나 매핑이 실패하는 문제가 발생했습니다.
  * **해결**: 애플리케이션 구동 시 Riot Data Dragon API에서 챔피언 데이터를 비동기 동적 로드(`@PostConstruct`)하도록 구현했습니다. 통신 장애 시 기본 로컬 데이터로 대체되는 **Fallback 메커니즘**과, 신규 챔피언(암베사, 오로라, 크산테 등)의 메타데이터를 즉시 덮어씌울 수 있는 **수동 보정(`applyManualOverrides`) 파이프라인**을 구축하여 서비스 무중단 안정성을 보장했습니다.

---

### 5. 시스템 아키텍처 & 데이터 파이프라인

#### 🏗️ System Architecture
```
┌─────────────────────────────────────────────────────────────┐
│                    사용자 (Web Browser)                     │
└──────────────────────────────┬──────────────────────────────┘
                               │ HTTP (Form / Multi-Tab)
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                 Spring Boot 3.5.7 (MVC)                     │
│  - CoachController / AnalysisService / AiCoachingService    │
└──────────────┬──────────────────────────────┬───────────────┘
               │                              │
               ▼ RAG Context Injection        ▼ SearchHits Query
┌──────────────────────────────┐  ┌───────────────────────────┐
│ Google Gemini 2.0 Flash API  │  │  Elasticsearch 8.11.1     │
│ (3줄 요약 전략 코칭 생성)   │  │  (대용량 매치 데이터 색인)│
└──────────────────────────────┘  └───────────▲───────────────┘
                                              │ Data Indexing
┌─────────────────────────────────────────────┴───────────────┐
│        RiotCrawlerService (@Scheduled 120초 주기)           │
│        - Tier Cascading (Challenger ➔ Grandmaster)          │
│        - Rate Limit Handler (1.2초 지연, 80회 제한)         │
└──────────────────────────────▲──────────────────────────────┘
                               │ API Request
┌──────────────────────────────┴──────────────────────────────┐
│                       Riot Games API                        │
│         - League-v4 / Match-v5 / Data Dragon CDN            │
└─────────────────────────────────────────────────────────────┘
```

#### 🔄 RAG AI Coaching Pipeline
```mermaid
flowchart LR
    A["사용자 입력 (상대 픽 + 내 챔피언 풀)"] --> B["AnalysisService"]
    B --> C["Elasticsearch 매치업 통계 검색"]
    C --> D{"표본 데이터 존재? (totalGames > 0)"}
    D -- YES --> E["통계 주입 프롬프트 (승률/KDA 기반)"]
    D -- NO --> F["일반 공략 프롬프트 (Cold Start 방어)"]
    E --> G["Google Gemini 2.0 Flash"]
    F --> G
    G --> H["한국어 3줄 요약 전술 코칭 반환"]
    H --> I["Thymeleaf 멀티 탭 UI 렌더링"]
```

---

### 🛠 Tech Stack

| 영역 | 사용 기술 |
|:---|:---|
| **Backend** | Java 17, Spring Boot 3.5.7, Spring Data Elasticsearch, Gradle |
| **Search Engine / DB** | Elasticsearch 8.11.1, Kibana |
| **AI / LLM** | Google Gemini 2.0 Flash API (RAG, Prompt Engineering) |
| **External API** | Riot Games API (League-v4, Match-v5), Riot Data Dragon CDN |
| **Frontend** | Thymeleaf, Bootstrap 5.3.2, HTML5/CSS3 |
| **Infrastructure / DevOps**| Docker, Docker Compose |
| **Tools** | Git, IntelliJ IDEA |
