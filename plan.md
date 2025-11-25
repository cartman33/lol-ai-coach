# 🏆 LoL AI Coach: 엘라스틱서치 기반 개인화 밴픽 가이드 서비스

## 1. 프로젝트 개요 (Overview)
**"나만의 챔피언 폭으로 상대를 카운터 칠 수 있을까?"**

기존 전적 검색 사이트(OP.GG 등)는 전체 유저의 평균적인 통계만 제공하여, 특정 챔피언 숙련도가 낮은 사용자에게는 실질적인 도움이 되지 못했습니다.
본 프로젝트는 **Elasticsearch의 실시간 분석 능력**과 **Riot API의 천상계(Challenger) 데이터**를 활용하여, 사용자의 챔피언 폭(Pool) 내에서 상대 챔피언을 상대하기 가장 유리한 픽을 추천하고, **Generative AI**를 통해 구체적인 라인전 전략을 코칭해 주는 서비스입니다.

---

## 2. 기술 스택 (Tech Stack)

| 구분 | 기술 (Version) | 선정 이유 |
| :--- | :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.5.7 | 안정적인 서버 구축 및 Riot API 연동 |
| **Database** | **Elasticsearch 8.11.1** | 대용량 게임 데이터의 실시간 집계(Aggregation) 및 검색 |
| **Infra** | **Docker & Docker Compose** | ES, Kibana 등 개발 환경의 컨테이너화 및 배포 용이성 |
| **AI** | **Cursor & Google Gemini API** | **AI-Assisted Development(Cursor)** 및 **RAG 기반 전략 코칭(Gemini 2.0 Flash)** 구현 |
| **Frontend** | Thymeleaf, Bootstrap 5 | 빠르고 직관적인 웹 인터페이스 구현 |
| **VCS** | Git, GitHub | 형상 관리 및 협업 |

---

## 3. 시스템 아키텍처 (Architecture)

1.  **Data Pipeline:** Riot API → Spring Boot (Scheduler/Crawler) → Elasticsearch (Index: matches)
2.  **Analysis Flow:** User Input → Spring Boot → Elasticsearch Query (Filtering & Aggregation) → Statistics Result
3.  **AI Coaching:** Statistics Result → Prompt Engineering → **Google Gemini API** → Coaching Text Generation

---

## 4. 주요 기능 (Key Features)

### 1) 무한 데이터 수집기 (Infinite Crawler)
* **@Scheduled**를 활용하여 서버 가동 중 2분마다 자동으로 천상계 데이터를 수집.
* **Tier Cascading:** 챌린저 → 그랜드마스터 → 마스터 순으로 데이터를 순환 수집하여 표본 확보.
* API Rate Limit(요청 제한)을 준수하는 안전한 로직 구현.

### 2) 맞춤형 챔피언 추천 (Smart Draft)
* **Input:** 내 챔피언 폭(My Pool), 상대 챔피언(Enemy Pick), 라인(Position).
* **Logic:** Elasticsearch의 실시간 쿼리를 통해 **동일 포지션 매치업** 승률을 계산하여 최적의 픽 추천.

### 3) AI 전략 코칭 (AI Strategy with Gemini)
* **Google Gemini 2.0 Flash 모델**을 활용하여 데이터 기반의 맞춤형 조언 생성.
* 데이터가 부족할 경우(Cold Start), AI의 일반적인 지식(Knowledge Base)을 활용하여 라인전 팁과 아이템 트리를 제공하는 **하이브리드 응답 시스템** 구현.

### 4) 프론트엔드 최적화 (Frontend Optimization)
* **Riot Data Dragon CDN 활용:** 챔피언 이미지를 서버에 저장하지 않고 실시간 CDN으로 로딩하여 서버 부하 감소.
* **동적 UI:** 데이터 수집 현황에 따라 승률 그래프와 안내 메시지를 유동적으로 표시.

---

## 5. 개발 일정 (Timeline) - 3주 완성

### 📅 1주차: 환경 구축 및 데이터 파이프라인
* [x] Spring Boot 프로젝트 생성 및 환경 설정 (JDK 17, Gradle).
* [x] Docker Compose를 이용한 Elasticsearch 8.11.1, Kibana 설치.
* [x] Riot API 연동 및 Crawler 구현 (자동 수집 스케줄러 완성).
* [x] 데이터 영구 저장을 위한 Docker Volume 설정.

### 📅 2주차: 검색 로직 및 AI 연동
* [x] Elasticsearch `MatchRepository` 및 복합 쿼리 구현.
* [x] 승률 계산 로직(AnalysisService) 구현 (라인/포지션 필터링 포함).
* [x] **Google Gemini API** 연동 및 프롬프트 엔지니어링 최적화.
* [x] 데이터 부족 시 AI가 대체 응답을 하는 예외 처리 로직 구현.

### 📅 3주차: 웹 프론트엔드 및 최종 리허설
* [x] Thymeleaf + Bootstrap을 활용한 반응형 웹 화면 개발.
* [x] 챔피언 이미지 선택 및 멀티 탭(Tab) UI 구현.
* [ ] 데이터 축적 후 전체 시스템 통합 테스트 (E2E Test) 및 버그 수정.
* [ ] 최종 발표 자료(PPT) 작성 및 시연 영상 준비.

---

## 6. 예상되는 어려움 및 해결 방안
* **Riot API 제한:** API Key가 24시간마다 만료됨.
    * -> *해결:* `application.properties` 분리 및 재발급 프로세스 확립, 스케줄러에 Rate Limit 안전 장치 추가.
* **초기 데이터 부족:** 특정 매치업 데이터가 없을 때 화면이 비어 보임.
    * -> *해결:* **Hybrid Response 전략** 도입. 통계가 없으면 "수집 중" 배지를 띄우고, **Google Gemini AI**를 강제 호출하여 전략 팁이라도 제공함으로써 사용자 경험(UX) 유지.

## 6. 추가 or 수정 요소 & 앞으로 수익화 방법
* **추가 or 수정 요소:** 멜, 유나라, 자헨등 2025년에 추가된 챔피언이 아직 목록에 추가가 안됨 
    * -> *해결방법:* 하드 코딩으로 수정 예정 
* **수익화 방법:** 
    * -> *해결방법:* **광고, 프로게이머 전략** 하단, 측면 광고 표시, AI 팁 아래에 프로게이머의 라인전 팁을 받아 표시해 월 정액 회원제로 프로게이머의 팁을 볼 수 있게 함
  