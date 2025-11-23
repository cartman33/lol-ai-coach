# 🏆 LoL AI Coach: 엘라스틱서치 기반 개인화 밴픽 가이드 서비스

## 1. 프로젝트 개요 (Overview)
**"나만의 챔피언 폭으로 상대를 카운터 칠 수 있을까?"**

기존 전적 검색 사이트(OP.GG 등)는 전체 유저의 평균적인 통계만 제공하여, 특정 챔피언 숙련도가 낮은 사용자에게는 실질적인 도움이 되지 못했습니다.
본 프로젝트는 **Elasticsearch의 실시간 분석 능력**과 **Riot API의 천상계(Challenger) 데이터**를 활용하여, 사용자의 챔피언 폭(Pool) 내에서 상대 챔피언을 상대하기 가장 유리한 픽을 추천하고, **Generative AI**를 통해 구체적인 라인전 전략을 코칭해 주는 서비스입니다.

---

## 2. 기술 스택 (Tech Stack)

| 구분 | 기술 (Version) | 선정 이유 |
| :--- | :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.x | 안정적인 서버 구축 및 Riot API 연동 |
| **Database** | **Elasticsearch 8.x** | 대용량 게임 데이터의 실시간 집계(Aggregation) 및 검색 |
| **Infra** | **Docker & Docker Compose** | ES, Kibana 등 개발 환경의 컨테이너화 및 배포 용이성 |
| **AI** | **OpenAI API (or Mock)** | 데이터 기반의 자연어 전략 코칭 (RAG 구현) |
| **Frontend** | Thymeleaf, Bootstrap | 빠르고 직관적인 웹 인터페이스 구현 |
| **VCS** | Git | 형상 관리 |

---

## 3. 시스템 아키텍처 (Architecture)

1.  **Data Pipeline:** Riot API → Spring Boot (Crawler) → Elasticsearch (Index: matches)
2.  **Analysis Flow:** User Input → Spring Boot → Elasticsearch Query (Filtering & Aggregation) → Statistics Result
3.  **AI Coaching:** Statistics Result → Prompt Engineering → ChatGPT API → Coaching Text Generation

---

## 4. 주요 기능 (Key Features)

### 1) 천상계 데이터 수집기 (Riot Crawler)
* Riot API를 활용하여 챌린저/그랜드마스터 티어의 매치 데이터를 수집.
* API Rate Limit(요청 제한)을 준수하는 스케줄링 로직 구현 (`Bucket4j` or `Thread.sleep`).
* `PUUID` 기반의 정밀한 매치 조회 및 데이터 정제.

### 2) 맞춤형 챔피언 추천 (Smart Draft)
* **Input:** 내 챔피언 폭(My Pool), 상대 챔피언(Enemy Pick).
* **Logic:** Elasticsearch의 `Terms Aggregation`을 활용하여 내 챔피언 중 승률, 라인 킬 확률이 가장 높은 픽 추천.

### 3) AI 전략 코칭 (AI Strategy)
* 추천된 챔피언의 핵심 아이템 트리, 룬, 상대법 데이터를 텍스트로 변환.
* LLM(거대언어모델)을 통해 "3줄 요약 라인전 팁" 생성 및 제공. 

* ### 4) 프론트엔드 최적화 (Frontend Optimization)
* **Riot Data Dragon CDN 활용:**
    * 챔피언 이미지 등 정적 리소스(Static Assets)를 서버에 직접 저장하지 않고, 라이엇의 CDN 주소를 활용하여 실시간 렌더링.
    * 이를 통해 **서버 스토리지 용량을 절약**하고 **웹 로딩 속도를 최적화**.
* **시각적 데이터 표현:**
    * 승률 데이터를 Bootstrap Progress Bar 등을 활용해 직관적인 그래프로 시각화.

---

## 5. 개발 일정 (Timeline) - 3주 완성

### 📅 1주차: 환경 구축 및 데이터 파이프라인
* [x] Spring Boot 프로젝트 생성 및 환경 설정 (JDK 17, Gradle).
* [x] Docker Compose를 이용한 Elasticsearch, Kibana 설치.
* [ ] Riot API 연동 및 `RiotTest` 연결 확인.
* [ ] **핵심:** `CrawlerService` 구현하여 챌린저 게임 데이터 1,000건 이상 수집 및 적재.

### 📅 2주차: 검색 로직 및 AI 연동
* [ ] Elasticsearch `MatchRepository` 구현 (복합 쿼리 작성).
* [ ] 승률 계산 및 추천 알고리즘(Service 계층) 로직 구현.
* [ ] ChatGPT API 연동 및 프롬프트 엔지니어링 테스트.
* [ ] Console 상에서 입력/출력 테스트 완료.

### 📅 3주차: 웹 프론트엔드 및 최종 리허설
* [ ] Thymeleaf를 활용한 사용자 입력 화면(Input) 및 결과 화면(Result) 개발.
* [ ] Bootstrap 적용으로 UI 개선.
* [ ] 전체 시스템 통합 테스트 (E2E Test).
* [ ] 최종 발표 자료(PPT) 작성 및 시연 영상 준비.

---

## 6. 예상되는 어려움 및 해결 방안
* **Riot API 제한:** API Key가 만료되거나 요청 횟수 제한에 걸릴 수 있음.
    * -> *해결:* `Thread.sleep`으로 요청 간격을 조절하고, 수집된 데이터는 DB에 영구 저장하여 API 의존도를 낮춤.
* **데이터 부족:** 특정 챔피언 매치업 데이터가 부족할 수 있음.
    * -> *해결:* 데이터가 없을 경우 '카운터 픽' 통계(전체 데이터)를 차순위로 보여주는 Fallback 로직 구현.