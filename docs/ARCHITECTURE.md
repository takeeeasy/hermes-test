# 시스템 아키텍처 설계서 (System Architecture)

> **기반 문서:** [PROJECT_SPEC.md](./PROJECT_SPEC.md), [PRD.md](./PRD.md)
> **관련 ADR:** [ADR-001](./ADR/001-project-init.md)
> **버전:** 1.0
> **작성일:** 2026-08-07

---

## 1. 아키텍처 개요

### 1.1 설계 원칙

- **Modular Monolith 우선** — 단일 배포 단위로 유지하되 내부를 도메인(Bounded Context) 기반 모듈로 분리한다. 필요 시점에 모듈 단위로 서비스 추출(Extract)하는 전환 경로를 확보한다.
- **Raw Data 보존** — 외부 API 원본 응답을 그대로 저장하고, 가공 데이터와 분리한다.
- **Source별 Adapter 패턴** — 데이터 소스 추가/교체가 용이하도록 수집을 추상화한다.
- **LLM Provider 비종속 AI Gateway** — 모델(Xiaomi MiMo v2.5 Pro, GLM 5.2, GLM 5-Turbo 등) 교체 시 앱 코드 수정을 최소화한다.
- **AI는 실데이터 Context 기반** — 저장된 경제 데이터를 조회해 LLM에 주입한다.
- **의존 방향 규칙** — 외부/내부 모듈 간 의존은 반드시 인터페이스를 통해, 항상 "상위 → 하위" 단일 방향으로 흐른다.

### 1.2 전체 시스템 다이어그램

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                            Client Layer                                          │
│                                                                                  │
│   ┌─────────────────────┐        ┌─────────────────────┐                          │
│   │  Next.js Web App     │        │  iOS App (SwiftUI)  │                          │
│   │  (Dashboard/Chat/    │        │  (Dashboard/Calendar/│                         │
│   │   Report/Calendar)   │        │   Chat/Report/       │                         │
│   └──────────┬──────────┘        │   Settings)          │                         │
│              │                   └──────────┬──────────┘                          │
└──────────────┼──────────────────────────────┼─────────────────────────────────────┘
               │          HTTPS / REST + SSE (Streaming)                            │
               ▼                              ▼                                     │
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                          Application Layer (Spring Boot, Modular Monolith)        │
│                                                                                    │
│  ┌───────────────────────────────────────────────────────────────────────────────┐ │
│  │                    Presentation Layer (REST Controllers)                      │ │
│  │  /api/indicators · /api/calendar/events · /api/chat · /api/reports · /api/auth │ │
│  └───────────────────────────────────────────────────────────────────────────────┘ │
│  ┌───────────────────────────────────────────────────────────────────────────────┐ │
│  │                         Application Layer (Use Cases)                         │ │
│  │  DashboardQuery  ·  ChatService  ·  ReportService  ·  AuthService             │ │
│  │  CalendarService  ·  CollectorOrchestrator                                     │ │
│  └───────────────────────────────────────────────────────────────────────────────┘ │
│  ┌───────────────────────────────────────────────────────────────────────────────┐ │
│  │                    Domain Layer (Bounded Contexts / Modules)                  │ │
│  │                                                                               │ │
│  │  ┌───────────────┐ ┌───────────────┐ ┌───────────────┐ ┌───────────────┐      │ │
│  │  │ Data          │ │ Market Data   │ │ AI Analysis   │ │ Report        │      │ │
│  │  │ Collection    │ │               │ │               │ │               │      │ │
│  │  └───────────────┘ └───────────────┘ └───────────────┘ └───────────────┘      │ │
│  │  ┌───────────────┐ ┌───────────────┐                                          │ │
│  │  │ User &        │ │ Notification  │                                          │ │
│  │  │ Settings      │ │ /Calendar     │                                          │ │
│  │  └───────────────┘ └───────────────┘                                          │ │
│  └───────────────────────────────────────────────────────────────────────────────┘ │
│  ┌───────────────────────────────────────────────────────────────────────────────┐ │
│  │                       Infrastructure Layer                                    │ │
│  │  PostgresRepository · FredClient · TreasuryClient · LlmGateway · JwtProvider  │ │
│  │  Spring Scheduler  ·  CacheProvider(선택)  ·  ObjectStorage(선택)             │ │
│  └───────────────────────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────────────────────┘
               │                                    │
               ▼                                    ▼
   ┌────────────────────┐            ┌─────────────────────────────────┐
   │    PostgreSQL       │            │        External APIs            │
   │  (pgvector 예비)    │            │  FRED · Treasury · BLS · BEA · │
   │  Raw/Series/Users/  │            │  MarketData(환율·원자재)        │
   │  Chats/Reports      │            └─────────────────────────────────┘
   └────────────────────┘
               │
               ▼
        ┌─────────────┐
        │  LLM        │
        │  Providers  │  MiMo · GLM 5.2 · GLM 5-Turbo ...
        └─────────────┘
```

### 1.3 레이어 구성

| 레이어 | 책임 | 주요 구성 요소 | 의존 규칙 |
|--------|------|--------------|----------|
| **Presentation** | HTTP 진입점, 요청/응답 DTO 변환, 인증 필터 | REST Controller, DTO, Security Filter | Application 레이어만 참조 |
| **Application** | Use Case 실행, 트랜잭션 경계, 오케스트레이션, DTO 변환 | Service(UseCase), Command/Query, DTO Mapper | Domain만 참조, Infrastructure 인터페이스 사용 |
| **Domain** | 비즈니스 규칙, 도메인 모델, 정책 | Entity, Aggregate Root, Value Object, Domain Service, Repository Interface, Domain Event | 순수 Java, 외부 기술 무지 |
| **Infrastructure** | 기술 구현(DB, 외부 API, LLM, Security), Adapter 구현체 | JPA Repository, WebClient Client, LlmGateway 구현체, Scheduler | Domain 인터페이스 구현, 하위 계층 의존 없음 |

> **포트·어댑터(Hexagonal) 성격** — Domain에서 정의한 인터페이스를 Infrastructure가 구현하는 구조로, DB·외부 API·LLM Provider 교체가 도메인 코드에 영향을 주지 않는다.

---

## 2. DDD Bounded Context 정의 (가장 중요)

도메인을 **6개의 Bounded Context**로 분리한다. 각 Context는 독립적인 모듈(패키지)로 격리되며, 다른 Context의 내부 구현에 직접 접근하지 않고 **공개 API(Application Service Interface) 또는 Domain Event**로만 협력한다.

### 2.1 Context 개요

| # | Bounded Context | 모듈 | 책임 요약 | 핵심(Core)/지원(Supporting)/일반(Generic) |
|---|-----------------|------|-----------|------------------------------------------|
| 1 | Data Collection | `data-collection` | 외부 경제 데이터 수집·Raw 보존·정규화 | Supporting |
| 2 | Market Data | `market-data` | 지표 조회·가공·시계열 서비스 제공 | **Core** |
| 3 | AI Analysis | `ai-analysis` | 질문 분석, 실데이터 Context 구성, LLM 호출 | **Core** |
| 4 | Report | `report` | 1페이지 AI 리포트 생성·이력 관리 | Supporting |
| 5 | User & Settings | `user-settings` | 사용자 인증·권한·설정 | Generic |
| 6 | Notification/Calendar | `notification-calendar` | 경제 이벤트·실적 캘린더, 알림 | Supporting |

---

### 2.2 Context별 상세 정의

#### BC-1: Data Collection Context (데이터 수집)

- **책임:** 외부 API(FRED, Treasury, BLS, BEA, Market Data)에서 데이터를 정기 수집하고, 원본(Raw)을 보존하며, 표준 시계열로 정규화·저장한다. 수집 실패 재시도와 소스별 격리(Circuit)를 담당한다.
- **핵심 도메인 엔티티:**
  - `Source` — 데이터 소스 정의(FRED, Treasury, BLS, BEA, MARKET)
  - `RawData` — 외부 API 원본 응답(JSON 원문 보존)
  - `Series` — 정규화된 시계열 정의(코드, 이름, 단위, 주기, 소스)
  - `DataPoint` — 시계열 데이터 포인트(기준일, 값)
- **애그리거트 루트:**
  - `Series` (Root) → `DataPoint` 집합을 관리. `source + code + timestamp` 유니크 제약으로 멱등성 보장.
  - `RawData` (Root) — 수집 단위당 원본 저장, `seriesCode + fetchedAt` 유니크.
- **외부 통신:** `GET /external/{source}/{series}` (내부 호출용, 시장 데이터/원자재)

#### BC-2: Market Data Context (지표 조회 및 가공)

- **책임:** 수집된 데이터를 기반으로 대시보드가 필요로 하는 **지표 카탈로그**와 시계열을 제공한다. Spread(10Y-2Y) 같은 **파생 지표 계산**을 담당하고, 현재값·이전값·변화율을 산출한다.
- **핵심 도메인 엔티티:**
  - `Indicator` — 사용자에게 노출되는 지표 정의(코드, 그룹, 단위, 설명)
  - `IndicatorGroup` — 지표 그룹(금리/통화, 환율/원자재, 거시경제)
  - `DerivedSeries` — 계산식 기반 파생 시계열(예: 10Y-2Y = 10Y − 2Y)
  - `QuoteSnapshot` — 최신값 스냅샷(현재값, 이전값, 변화율)
- **애그리거트 루트:**
  - `Indicator` (Root) → `DerivedSeries`/시계열 참조와 그룹핑을 관리
- **외부 통신:**
  - `GET /api/indicators` · `GET /api/indicators/{code}/series?range=1M|3M|6M|1Y|5Y` · `GET /api/indicators/{code}/latest`
  - ← Data Collection으로부터 정규화된 시계열 수신(내부 참조)
  - → AI Analysis에 데이터셋 제공(지표 시리즈 조회 인터페이스)

#### BC-3: AI Analysis Context (AI 채팅 및 분석)

- **책임:** 사용자 자연어 질문을 분석해 관련 지표를 결정하고, **저장된 실데이터를 Context로** 구성한 뒤 AI Gateway를 통해 LLM을 호출한다. 답변의 근거(데이터 소스·지표·기간)를 함께 산출하고 질문/답변 이력을 저장한다.
- **핵심 도메인 엔티티:**
  - `Conversation` — 사용자-질문 세션
  - `Message` — 질문/답변 메시지(역할, 본문, 메타데이터)
  - `EvidenceContext` — 답변 근거(사용된 지표 코드, 시리즈, 기간, 소스, 값 요약)
  - `AnalysisRequest` — 지표 선정 → 데이터셋 구성 → LLM 호출 요청
- **애그리거트 루트:**
  - `Conversation` (Root) → `Message`, `EvidenceContext` 집합을 관리
- **외부 통신:**
  - `POST /api/chat` · `GET /api/chat`
  - → Market Data에서 실데이터 시리즈 조회
  - → AI Gateway(Infrastructure)를 통해 LLM Provider 호출
  - → Report Context에 리포트 생성 요청(도메인 이벤트)

#### BC-4: Report Context (AI 리포트 생성 및 관리)

- **책임:** 고정된 1페이지 리포트 템플릿(Market Overview, Key Changes, Liquidity, Inflation, Interest Rate, Dollar, Commodities, Risk Factors, AI Conclusion)으로 리포트를 생성하고, 생성 이력을 저장·조회·재생성한다.
- **핵심 도메인 염티티:**
  - `Report` — 생성된 리포트(버전, 상태, 생성일, 관련 기간)
  - `ReportSection` — 리포트 섹션별 내용(섹션명, 마크다운, 순서)
  - `ReportSourceContext` — 리포트에 사용된 데이터 근거(지표·기간·소스)
- **애그리거트 루트:**
  - `Report` (Root) → `ReportSection`, `ReportSourceContext` 집합을 관리
- **외부 통신:**
  - `POST /api/reports` · `GET /api/reports` · `GET /api/reports/{id}`
  - ← AI Analysis에서 생성 요청 수신
  - → AI Gateway를 통해 LLM 호출(리포트 생성용 프롬프트)

#### BC-5: User & Settings Context (사용자 관리 및 설정)

- **책임:** 회원가입/로그인, JWT 인증·인가, 사용자 프로필 및 설정(선호 지표 고정, 알림 설정)을 관리한다. 개인용 서비스이므로 사용자 1인 기준으로 운영되나 다중 사용자 확장 가능한 스키마로 설계한다.
- **핵심 도메인 엔티티:**
  - `User` — 사용자 계정(이메일, 비밀번호 해시, 역할)
  - `UserSettings` — 사용자 설정(알림, UI, 선호 지표)
  - `RefreshToken` — JWT 재발급용 토큰
- **애그리거트 루트:**
  - `User` (Root) → `UserSettings`를 소유
- **외부 통신:**
  - `POST /api/auth/signup` · `POST /api/auth/login` · `GET/PUT /api/settings`
  - → 모든 Context에 사용자 식별자·권한 제공(인증 필터)

#### BC-6: Notification/Calendar Context (이벤트 캘린더)

- **책임:** CPI·PCE·FOMC·NFP 등 경제 이벤트와 사용자 실적 발표일을 캘린더로 관리하고, 중요도(High/Medium/Low)를 표시하며, 설정된 알림을 트리거한다.
- **핵심 도메인 엔티티:**
  - `CalendarEvent` — 캘린더 이벤트(제목, 발표일시, 중요도, 이벤트 유형, 연관 지표 코드)
  - `EarningsEvent` — 사용자 실적 발표 일정(종목, 발표일)
  - `Notification` — 전송 예정 알림(사용자, 채널, 상태)
  - `NotificationSchedule` — 알림 발송 규칙(이벤트 N일 전, 시간)
- **애그리거트 루트:**
  - `CalendarEvent` (Root) — 경제 이벤트
  - `EarningsEvent` (Root) — 사용자 실적 일정
- **외부 통신:**
  - `GET /api/calendar/events?from=&to=` · `POST/PUT/DELETE /api/calendar/events`
  - → User & Settings에서 알림 설정 조회
  - → (Phase 4) Push Notification 발송

### 2.3 Context Map (Context 간 관계)

```
┌────────────────────┐         정규화된 Series/DataPoint (연관/전달)
│  Data Collection    │ ─────────────────────────────────────┐
│  (지원)             │                                      ▼
└────────────────────┘                           ┌────────────────────┐
                                                 │  Market Data        │
        ┌──────────────────────────────────────► │  (핵심/Core)         │
        │  실데이터 Series 조회                   └─────┬──────────────┘
        │                                             │  실데이터 Context 제공
        ▼                                             ▼
┌────────────────────┐          분석 결과/이벤트      ┌────────────────────┐
│  AI Analysis        │ ───────────────────────────► │  Report             │
│  (핵심/Core)         │        Report 생성 요청      │  (지원)              │
└────────────────────┘                              └────────────────────┘
        ▲
        │  인증/사용자 식별
┌────────────────────┐
│  User & Settings    │
│  (일반)              │
└────────────────────┘

┌────────────────────┐         알림 설정/사용자 식별   ┌────────────────────┐
│  User & Settings    │ ────────────────────────────► │ Notification/Calendar│
└────────────────────┘                                │ (지원)               │
                                                      └────────────────────┘

※ AI Analysis, Market Data, Report 는 User & Settings 의 인증 컨텍스트를 공유한다.
※ 모든 Context 는 PostgreSQL (공유 DB) 을 사용하되, 모듈별 테이블 스키마를 격리한다.
※ Cross-BC 협력은 Application Service 인터페이스 또는 Domain Event 로만 수행한다.
```

**Context 간 협력 규칙**

- **업스트림 → 다운스트림:** Data Collection → Market Data → AI Analysis → Report 방향으로 흐른다.
- **인증:** User & Settings는 인증 컨텍스트로, 나머지 Context는 사용자 식별 정보를 주입받아 사용한다.
- **데이터 격리:** 공유 DB를 사용하되 각 Context의 테이블은 모듈 접두사로 격리하고, 타 Context 테이블에 직접 접근하지 않는다.
- **이벤트:** Report 생성 요청처럼 비동기 협력이 필요한 경우 Spring `ApplicationEventPublisher` 기반 도메인 이벤트를 사용한다.

---

## 3. 모듈 구조 (Spring Boot Modular Monolith)

> 단일 애플리케이션(`backend`) 안에 6개 모듈을 분리한다. 각 모듈은 독립 패키지로 존재하며, 모듈 간 참조는 `module` 하위 `api` 인터페이스를 통해서만 허용한다. 추후 필요 시 각 모듈을 독립 서비스로 추출할 수 있다.

```
backend/
├── build.gradle / settings.gradle
├── src/main/java/com/example/macroai/
│   ├── application/                      # Application Layer (전역)
│   │   ├── common/                       # 공통 유틸·예외·응답 규격
│   │   ├── security/                     # JWT 인증/인가 필터, 토큰 발급
│   │   └── config/                       # 공통 설정 (DB, Redis, WebClient, Scheduler)
│   │
│   ├── data-collection/                  # BC-1 Data Collection
│   │   ├── domain/
│   │   │   ├── model/                    # Source, RawData, Series, DataPoint
│   │   │   ├── repository/               # SeriesRepository 등 (interface)
│   │   │   └── service/                  # Domain Service (정규화 정책)
│   │   ├── application/
│   │   │   ├── port/                     # 외부 수집 포트(인터페이스)
│   │   │   └── CollectorOrchestrator.java
│   │   ├── infrastructure/
│   │   │   ├── adapter/                  # FredAdapter, TreasuryAdapter, BlsAdapter,
│   │   │   │                             # BeaAdapter, MarketDataAdapter
│   │   │   ├── client/                   # WebClient 구현
│   │   │   ├── repository/               # JPA 구현체
│   │   │   └── scheduler/                # DailyDataCollectionScheduler, HourlyMarketScheduler
│   │   └── web/                          # (내부/관리용) 수집 상태 API
│   │
│   ├── market-data/                      # BC-2 Market Data
│   │   ├── domain/
│   │   │   ├── model/                    # Indicator, IndicatorGroup, DerivedSeries, QuoteSnapshot
│   │   │   ├── repository/               # IndicatorRepository 등
│   │   │   └── service/                  # Spread 계산 등 Derived 지표 정책
│   │   ├── application/
│   │   │   └── DashboardQuery.java       # 지표 목록/시계열/최신값 조회 Use Case
│   │   ├── infrastructure/repository/
│   │   └── web/
│   │       └── IndicatorController.java  # /api/indicators
│   │
│   ├── ai-analysis/                      # BC-3 AI Analysis
│   │   ├── domain/
│   │   │   ├── model/                    # Conversation, Message, EvidenceContext
│   │   │   ├── repository/               # ConversationRepository
│   │   │   └── service/                  # ContextBuilder, PromptPolicy
│   │   ├── application/
│   │   │   ├── ChatService.java
│   │   │   └── prompt/                   # 채팅 프롬프트 템플릿
│   │   ├── infrastructure/
│   │   │   └── gateway/                  # AiGateway 인터페이스 구현(Streaming 지원)
│   │   └── web/
│   │       └── ChatController.java       # /api/chat (SSE 스트리밍)
│   │
│   ├── report/                           # BC-4 Report
│   │   ├── domain/
│   │   │   ├── model/                    # Report, ReportSection, ReportSourceContext
│   │   │   ├── repository/               # ReportRepository
│   │   │   └── service/                  # ReportTemplate, ReportPolicy
│   │   ├── application/
│   │   │   ├── ReportService.java
│   │   │   └── listener/                 # ReportRequestedEventListener (비동기 생성)
│   │   ├── infrastructure/gateway/       # AiGateway 구현체(리포트용)
│   │   └── web/
│   │       └── ReportController.java     # /api/reports
│   │
│   ├── user-settings/                    # BC-5 User & Settings
│   │   ├── domain/
│   │   │   ├── model/                    # User, UserSettings, RefreshToken
│   │   │   ├── repository/               # UserRepository
│   │   │   └── service/                  # PasswordPolicy
│   │   ├── application/
│   │   │   ├── AuthService.java          # 회원가입/로그인/JWT 발급
│   │   │   └── SettingsService.java
│   │   ├── infrastructure/
│   │   │   ├── security/                 # JwtProvider, JwtAuthenticationFilter
│   │   │   └── repository/
│   │   └── web/
│   │       └── AuthController.java       # /api/auth
│   │       └── SettingsController.java   # /api/settings
│   │
│   └── notification-calendar/            # BC-6 Notification/Calendar
│       ├── domain/
│       │   ├── model/                    # CalendarEvent, EarningsEvent, Notification
│       │   ├── repository/               # CalendarEventRepository
│       │   └── service/                  # EventImportPolicy (경제 캘린더 반영)
│       ├── application/
│       │   ├── CalendarService.java
│       │   └── NotificationService.java  # 알림 스케줄/전송 트리거
│       ├── infrastructure/
│       │   ├── scheduler/                # CalendarEventSyncScheduler
│       │   └── push/                     # (Phase 4) APNs Provider
│       └── web/
│           └── CalendarController.java   # /api/calendar/events
│
└── src/main/resources/
    ├── application.yml
    └── db/migration/                     # Flyway 스키마 마이그레이션
```

### 3.1 모듈 분리 규칙

| 규칙 | 내용 |
|------|------|
| 패키지 경계 | `com.example.macroai.<module>` 단위로 격리, 모듈 간 클래스 직접 참조 금지 |
| 협력 수단 | 각 모듈의 `application` 계층에 공개 인터페이스(포트)를 두고 이를 통해서만 협력 |
| DB 격리 | 테이블 접두사 사용 — `dc_`(Data Collection), `md_`(Market Data), `ai_`(AI Analysis), `rp_`(Report), `us_`(User), `nc_`(Calendar/Notification) |
| 트랜잭션 | 트랜잭션 경계는 Application Service에 부여, Context 간 호출 시에도 단일 트랜잭션 금지(독립 커밋) |
| 테스트 | 모듈별 `@Nested`/패키지 기반 테스트 구성, 외부 API·LLM은 Mock |

---

## 4. 데이터 수집 아키텍처

### 4.1 Adapter 패턴 구조

수집은 "공통 수집 파이프라인 + 소스별 Adapter"로 구성된다. Scheduler는 소스 무관한 오케스트레이션만 수행하고, 소스별 차이는 Adapter가 흡수한다.

```
                    ┌──────────────────────────────────────────────────────────┐
                    │              CollectorOrchestrator (Application)         │
                    │  1. 소스별 수집 요청 조회  2. 재시도/Backoff  3. 결과 기록   │
                    └────────────────────────────┬─────────────────────────────┘
                                                 │  CollectionPort (인터페이스)
                                                 ▼
            ┌─────────────────────────────────────────────────────────────────┐
            │                    CollectionAdapter (Port 구현)                │
            │  fetchRaw() → RawData 반환   mapToSeries() → 표준 시계열 변환      │
            └───────┬──────────┬──────────┬──────────┬──────────────────────┘
                    │          │          │          │
                    ▼          ▼          ▼          ▼
            ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌───────────────────┐
            │ Fred     │ │ Treasury │ │ BLS      │ │ BEA               │
            │ Adapter  │ │ Adapter  │ │ Adapter  │ │ Adapter           │
            └──────────┘ └──────────┘ └──────────┘ └───────────────────┘
            ┌───────────────────┐  ┌───────────────────┐
            │ MarketData        │  │ (추후) Python      │
            │ Adapter           │  │ Collector Service │
            │ (환율·원자재 다중  │  │ (HTTP로 확장)      │
            │  소스 대체 가능)   │  └───────────────────┘
            └───────────────────┘
```

**Adapter 구현 규약 (공통 인터페이스)**

```java
public interface CollectionPort {
    SourceType sourceType();                              // FRED, TREASURY, BLS, BEA, MARKET
    CollectionResult collect(CollectionJob job);          // 1회 수집 실행
}
```

**수집 파이프라인 (CollectorOrchestrator)**

```
Scheduler
   │
   ▼
[1. Job 조회/생성] ──▶ [2. CollectionPort.collect()] ──▶ [3. RawData 저장 (원본 보존)]
                                                              │
                                                              ▼
                                            [4. Series 정규화/DataPoint Upsert]
                                            (source+code+timestamp 유니크, 멱등)
                                                              │
                                                              ▼
                                            [5. 파생 지표 계산 (Spread 등)]
                                            → Market Data Context 로 전달
```

**Adapter별 수집 정책**

| Adapter | 소스 | 수집 대상 | 빈도 | 특징 |
|---------|------|----------|------|------|
| `FredAdapter` | FRED API | 금리, 10Y-2Y, M2, RRP, Reserve Balances, CPI | 일배치 | API 키 환경변수, `Series` 코드 매핑 테이블 사용 |
| `TreasuryAdapter` | Treasury.gov | 국채금리(10Y 등) | 일배치 | FRED와 이중화 가능, Raw 보존 |
| `BlsAdapter` | BLS API | NFP, CPI 등 | 발표 시 배치 | 발표일 트리거 |
| `BeaAdapter` | BEA API | GDP, PCE | 발표 시 배치 | 발표일 트리거 |
| `MarketDataAdapter` | Yahoo/AlphaVantage 등 | 환율(USD/KRW, USD/JPY), WTI, Brent, DXY, Gold, Silver, Copper | 분/시간 단위 | 다중 소스로 대체 가능 설계, rate limit 관리 |

### 4.2 스케줄러 구조

- **Spring `@Scheduled`** 기반, 새벽 배치(오전 2~6시)를 기본으로 실사용 시간대와 충돌을 피한다.
- **재시도:** 실패 시 Exponential Backoff(예: 3회, 1m→5m→30m), 이후 다음 스케줄에 자동 복구.
- **회로 차단(Circuit):** 소스별 연속 실패 시 해당 Adapter 수집을 일시 중단하고 알림을 남긴다.
- **이력:** `CollectionJob`/`CollectionLog` 테이블에 성공·실패·소요시간 기록, `GET` 수집 상태 API로 모니터링.

| Scheduler | 시간 | 대상 |
|-----------|------|------|
| `DailyDataCollectionScheduler` | 매일 02:00 (UTC) | FRED, Treasury |
| `MarketDataScheduler` | 1시간 간격 | 환율·원자재(시장 데이터) |
| `EconomicCalendarSyncScheduler` | 매일 06:00 (UTC) | 경제 이벤트 캘린더 반영 |
| `EventReleaseScheduler` | 발표일 트리거 | BLS, BEA 발표 시 수집 |

---

## 5. AI Gateway 아키텍처

### 5.1 구조

Application은 `AiGateway` 인터페이스에만 의존하고, Provider 구현체는 Infrastructure에 위치한다. 모델/Provider가 바뀌어도 도메인·애플리케이션 코드는 변경되지 않는다.

```
┌────────────────────────┐   ┌────────────────────────────────────────────┐
│  Application Layer      │   │            Infrastructure                 │
│  ChatService            │   │  ┌─────────────────────────────────────┐  │
│  ReportService          │──▶│  │   AiGateway (인터페이스)             │  │
│                         │   │  └──────────────┬──────────────────────┘  │
└────────────────────────┘   │                 │                          │
                             │                 ▼                          │
                             │   ┌──────────────────────────────┐         │
                             │   │  MiMoProvider (OpenAI 호환)   │         │
                             │   │  GlmProvider (GLM 5.2/5-Turbo)│         │
                             │   │  (모델별 구현체, 전환 가능)     │         │
                             │   └──────────────────────────────┘         │
                             └────────────────────────────────────────────┘
                                        │ HTTP/SSE
                                        ▼
                             ┌───────────────────────────┐
                             │   LLM Provider APIs        │
                             │   MiMo · GLM 5.2 · GLM     │
                             │   5-Turbo                  │
                             └───────────────────────────┘
```

### 5.2 Gateway 인터페이스 정의

```java
public interface AiGateway {
    // 일반 채팅 (스트리밍 응답)
    Stream<Chunk> chatStream(AiRequest request);

    // 일괄(논스트리밍) 응답 — 리포트 생성 등
    AiResponse chat(AiRequest request);
}

public record AiRequest(
    String model,                  // 선택 모델 (기본값은 설정에서 결정)
    String systemPrompt,           // 시스템 프롬프트 (Role 정의)
    List<MessageContext> context,  // 실제 경제 데이터 Context
    String userMessage,
    Map<String, Object> options    // temperature, maxTokens 등
) {}

public record AiResponse(String content, Usage usage, List<String> sources) {}
```

### 5.3 AI 분석 흐름 (실데이터 Context 기반)

```
사용자 질문 입력
   │
   ▼
[1. 질문 분석]  ── 관련 지표 코드 선정 (지표 키워드 → Indicator 매핑)
   │
   ▼
[2. 데이터 조회] ── Market Data Context 에서 최신/과거 시계열 조회 (1M/3M/6M/1Y)
   │
   ▼
[3. Context 구성] ── EvidenceContext 생성 (지표·기간·소스·주요 값 요약)
   │
   ▼
[4. 프롬프트 구성] ── system: 분석가 Role + 데이터 해석 지침
   │                user:  실데이터 요약 + 질문 (환각 방지 제약 포함)
   ▼
[5. LLM 호출] ── AiGateway → Provider (SSE 스트리밍)
   │
   ▼
[6. 근거 표시] ── 답변에 사용된 데이터 소스·지표·기간을 EvidenceContext 로 반환
   │
   ▼
[7. 이력 저장] ── Conversation/Message 저장
```

**프롬프트 인젝션 방어**
- 시스템 프롬프트에 "제공된 데이터 외 정보로 추측 금지" 등 Role 제약 명시
- 사용자 입력 길이 한도, 데이터 영역과 사용자 입력 영역을 구분(DELIMITER)
- 모델 응답에 근거 지표 코드 매칭 검증

---

## 6. 기술 스택 요약

| 영역 | 기술 | 비고 |
|------|------|------|
| 백엔드 | Java 21 + Spring Boot 3.x | Modular Monolith, Spring WebFlux(WebClient) |
| 아키텍처 | Modular Monolith + DDD Bounded Context | Spring Modulith 도입은 필요 시 검토 |
| DB | PostgreSQL 16 | pgvector 확장 예비 적용 |
| 스키마 관리 | Flyway | 버전별 마이그레이션 |
| 인증 | Spring Security + JWT | BCrypt 비밀번호 해시 |
| 데이터 수집 | Spring Scheduler + Adapter 패턴 | FRED, Treasury, BLS, BEA, Market Data |
| AI Gateway | 자체 인터페이스 + Provider 구현체 | MiMo v2.5 Pro, GLM 5.2, GLM 5-Turbo |
| 캐시 | (선택) Caffeine/Redis | 시계열 조회 성능 P95 < 1초 목표 |
| 웹 프론트엔드 | Next.js + TypeScript + React | ECharts/TradingView 검토, SSR/ISR |
| iOS | Swift + SwiftUI | Phase 4, REST API 재사용 |
| 인프라 | Ubuntu VPS + Docker Compose | 단일 서버, Hermes Agent 런타임 |
| CI/CD | GitHub Actions | 필요 시 도입 |
| 모니터링 | Spring Boot Actuator + (선택) Prometheus | 단계적 도입 |

---

## 7. 인프라 구성도

### 7.1 초기 구성 (MVP)

```
┌──────────────────────────────── Ubuntu VPS (단일 호스트) ────────────────────────────────┐
│                                                                                          │
│  ┌─────────────────────────────────────────────────────────────────────────────────────┐  │
│  │                            Docker Host                                             │  │
│  │                                                                                    │  │
│  │  ┌────────────────────────────┐    ┌────────────────────────────────────────────┐  │  │
│  │  │  backend (Spring Boot)     │    │  postgres (PostgreSQL 16)                  │  │  │
│  │  │  - 6 Domain Modules        │    │  - Raw/Series/User/Chat/Report 테이블     │  │  │
│  │  │  - Scheduler               │◄──►│  - pgvector 예비                          │  │  │
│  │  │  - AI Gateway              │    │  - 볼륨 백업                              │  │  │
│  │  └───────────┬────────────────┘    └────────────────────────────────────────────┘  │  │
│  │              │                                                                      │  │
│  │  ┌───────────▼────────────────┐                                                    │  │
│  │  │  web (Next.js, SSR)        │                                                    │  │
│  │  └────────────────────────────┘                                                    │  │
│  │                                                                                    │  │
│  │  (선택) redis · prometheus · hermes-agent-runner                                  │  │
│  └─────────────────────────────────────────────────────────────────────────────────────┘  │
│                                                                                          │
│  외부 통신: FRED/Treasury/BLS/BEA/MarketData API ── HTTPS ◄──►  backend                  │
│  외부 통신: LLM Provider (MiMo/GLM) ── HTTPS ◄──►  backend                               │
│  클라이언트: Web Browser / iOS App ── HTTPS ◄──► Nginx (reverse proxy)                  │
└──────────────────────────────────────────────────────────────────────────────────────────┘
```

### 7.2 배포 전략

- **GitHub 저장소**를 공유 작업 공간으로 사용하며, 모든 Agent 작업은 branch/PR 기반으로 진행한다.
- **배포 흐름:** Git push → (선택 CI: GitHub Actions) → Docker image build → Docker Compose 배포/재시작.
- **비밀 관리:** FRED API 키, JWT Secret, LLM API 키 등은 `.env` / Secret 관리로 저장하며 소스코드 커밋 금지.

### 7.3 운영 정책

| 항목 | 정책 |
|------|------|
| 가용성 | 단일 VPS 기준 목표 99%+, Docker restart policy(`unless-stopped`) |
| DB 백업 | PostgreSQL `pg_dump` 일일 백업 + 볼륨 스냅샷 |
| 로그 | 백엔드 JSON 로그, 수집 실패·AI 호출 오류 로그 집중 관리 |
| 성능 | 시계열 API 응답 P95 < 1초(캐시), 대시보드 첫 로딩 P95 < 3초 |
| 모니터링 | Spring Boot Actuator health 체크, 필요 시 Prometheus + Grafana 추가 |

---

*본 문서는 ADR-001 결정 사항을 기반으로 작성되었으며, 기술적 의사결정이 변경되면 ADR로 기록하고 본 문서를 갱신한다.*
