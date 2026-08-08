# ADR-001: Project Initialization and Technology Stack Selection

- **상태:** Accepted
- **날짜:** 2026-08-07
- **관련 문서:** [PROJECT_SPEC.md](../PROJECT_SPEC.md), [PRD.md](../PRD.md)

---

## Context (배경 및 문제 상황)

개인용 AI 거시경제 분석 플랫폼을 신규 구축해야 한다. 플랫폼은 미국 및 글로벌 거시경제 지표(금리, 유동성, 환율, 원자재, 물가, 고용 등)를 외부 API(FRED, Treasury.gov, BLS, BEA, 시장 데이터)에서 수집·저장하고, Web과 iOS 클라이언트에 모니터링 대시보드를 제공하며, 저장된 실제 데이터를 Context로 활용하는 AI 분석(채팅·1페이지 리포트)을 제공해야 한다.

해결해야 할 문제점:

1. **과도한 분산 설계 방지** — 초기 개발 인력이 적고 MVP를 빠르게 완성해야 하므로, 초기부터 MSA를 도입하면 인프라·운영 부담이 커진다.
2. **LLM Provider 종속 리스크** — AI 모델(예: Xiaomi MiMo v2.5 Pro, GLM 5.2, GLM 5-Turbo)은 교체가 잦고 비용·성능 특성이 상이하므로 특정 Provider에 결합하면 안 된다.
3. **외부 데이터 소스의 이질성** — 수집 대상 API마다 응답 형식, rate limit, 스케줄 정책이 다르며, 이 중 일부(예: Yahoo Finance)는 비공식이라 불안정하다.
4. **다양한 클라이언트** — Web(Next.js)과 iOS(SwiftUI)를 동시에 지원해야 하므로 단일 API 체계가 필요하다.
5. **Raw Data 보존 필요성** — 분석 정확성과 재가공 가능성을 위해 외부 원본 데이터를 그대로 보존해야 한다.

---

## Decision (결정 사항들)

### 1. Modular Monolith 아키텍처 선택 (MSA가 아닌 이유)

단일 배포 단위로 유지하되, 내부를 도메인 기반 모듈로 분리하는 **Modular Monolith** 아키텍처를 채택한다.

- 초기 MSA 도입 시 인프라(서비스 간 통신, 서비스 디스커버리, 분산 트랜잭션, 모니터링) 비용이 MVP 완성 속도를 저하시킨다.
- 개인용 서비스 특성상 트래픽·확장 압력이 낮아 분산 확장이 시급하지 않다.
- 도메인 경계(Bounded Context)는 모듈 경계로 미리 설계해 두어, 필요 시점에 각 모듈을 독립 서비스로 추출(Extract)하는 전환 경로를 확보한다.

### 2. Backend: Java + Spring Boot 선택 이유

REST API, 인증/인가, Scheduler, 외부 API 연동, Report 관리, AI Gateway를 담당하는 백엔드로 **Java 21 + Spring Boot**를 사용한다.

- 성숙한 생태계와 방대한 레퍼런스, 안정적인 장기 지원(LTS) 기반으로 개인 개발·에이전트 개발 모두에 적합하다.
- Spring Scheduler, Spring Data JPA, Spring Security, Spring WebClient(REST Client) 등 요구 기능을 표준 스택으로 충족한다.
- 데이터 수집(스케줄링), 모듈 분리(Spring Modulith) 등 Modular Monolith와 궁합이 좋다.

### 3. DB: PostgreSQL + pgvector 선택 이유

원본 경제 데이터, 가공 데이터, 사용자 데이터, 질문/답변, 리포트 이력을 **PostgreSQL**에 저장한다.

- 정형 시계열(지표 값), JSON(외부 응답 원본), 관계형 데이터를 하나의 DB로 통합 관리할 수 있다.
- 오픈소스이며 VPS 단일 서버에서 Docker로 운영하기 적합하다.
- **pgvector** 확장을 사용해 추후 AI Knowledge 검색(임베딩 기반 유사도 검색)이 필요해질 때 별도 Vector DB 도입 없이 확장할 수 있다.
- `source + series + timestamp` 기반 유니크 제약으로 중복 수집(멱등성)을 보장한다.

### 4. Web Frontend: Next.js + TypeScript 선택 이유

대시보드, AI Chat, Report UI를 **Next.js + TypeScript + React**로 구현한다.

- React 생태계의 방대한 컴포넌트·차트 라이브러리(ECharts, TradingView 계열) 활용이 용이하다.
- TypeScript로 API 응답 계약을 타입으로 강제하여 백엔드와의 통신 안정성을 높인다.
- SSR/ISR을 활용해 대시보드 성능 요구사항(첫 로딩 P95 < 3초)을 충족할 수 있다.
- Vercel 또는 Docker(Node.js) 기반 배포가 단순하다.

### 5. iOS: Swift + SwiftUI 선택 이유

Web과 동일한 백엔드 REST API를 사용하는 Native iOS 앱을 **Swift + SwiftUI**로 구현한다.

- Apple 공식 프레임워크로 최소 지원 버전(iOS 15+)에서 최신 선언형 UI 구현이 가능하다.
- 앱 규모(대시보드, 캘린더, 채팅, 리포트, 설정)에 맞는 가벼운 구조로 개발 속도가 빠르다.
- Push Notification(발표일 알림) 연동이 표준 API로 지원된다.
- iOS 개발은 Phase 4로 예정되어 있으나, REST API 중심 설계로 Web과 동일한 백엔드를 재사용한다.

### 6. AI Gateway 패턴 선택 (LLM Provider 비종속)

Application과 LLM Provider 사이에 **AI Gateway** 추상화 계층을 두어 특정 모델에 결합하지 않는다.

- 질문 분석, 지표 데이터 Context 구성, 리포트 생성을 담당하는 공통 인터페이스를 정의한다.
- Provider(예: Xiaomi MiMo v2.5 Pro, GLM 5.2, GLM 5-Turbo)는 Gateway 뒤에서 전환 가능하며, 모델별 API·비용·성능 변화에 유연하게 대응한다.
- AI 분석은 반드시 플랫폼에 저장된 실제 경제 데이터를 Context로 주입하는 흐름을 Gateway가 보장한다.

### 7. Data Collector: Spring Scheduler + Adapter 패턴 선택

데이터 수집은 초기에 **Spring Scheduler**를 사용하고, 데이터 소스별 **Adapter** 구조로 외부 API를 통합한다.

- `Scheduler → External Economic API → Raw Data → PostgreSQL` 파이프라인을 구축한다.
- 소스별로 FredCollector, TreasuryCollector, BlsCollector, BeaCollector, MarketDataCollector Adapter를 구현해 공통 수집 인터페이스로 통합한다.
- 소스별 rate limit·장애에 대한 재시도(Backoff)와 격리(Circuit)를 Adapter 단위로 처리한다.
- Raw Data(외부 응답 원본)를 보존하고, 전처리/정규화 → 지표 계산(예: Spread) → 서비스 제공으로 이어지는 레이어를 분리한다.
- 분석/전처리가 복잡해지면 Python Collector/Data Processing Service를 별도로 추가할 수 있도록 확장성을 확보한다.

### 8. 인프라: Docker 기반 단일 VPS 구성

초기 인프라를 **Ubuntu VPS + Docker + PostgreSQL + Hermes + GitHub**의 단순한 구성으로 운영한다.

- 단일 서버에 Docker Compose 기반으로 백엔드·DB·Agent 환경을 격리 배포한다.
- Agent 운영 플랫폼(Hermes)은 Docker 환경 안에서 Java, Gradle/Maven, Node.js, Python, Git, Docker CLI, Testing Tools를 제공한다.
- Redis, Vector DB, CI/CD(GitHub Actions), 모니터링은 필요 시점에 추가한다.
- 초기부터 과도한 분산 시스템을 도입하지 않는다.

---

## Consequences (결과 및 영향)

### 긍정적 영향 (Positive)

- 초기 인프라가 단순해 MVP(Phase 1) 완성 속도가 빠르다.
- 단일 DB·단일 배포 단위로 운영·백업·배포 절차가 단순하다.
- Adapter 구조 덕분에 데이터 소스 추가/교체가 용이하다.
- AI Gateway 덕분에 LLM 모델 교체 시 애플리케이션 코드 수정이 최소화된다.
- Raw Data 보존으로 재가공·감사가 가능하다.

### 부정적 영향 (Negative) 및 대응

- Modular Monolith는 단일 프로세스 특성상 대규모 트래픽 시 수평 확장이 제한된다 → 도메인 모듈 경계를 설계에 반영해 추후 서비스 추출 경로를 확보한다.
- 단일 VPS 장애 시 전체 서비스 중단 위험이 있다 → Docker 재시작 정책, DB 백업, 목표 가용성 99%로 관리한다.
- 무료 API의 rate limit·비공식 소스 불안정성 → Adapter별 재시도/Backoff, 공식 API 우선, 다중 소스 대체 설계로 완화한다.
- Scheduler 기반 수집은 실시간성이 낮다 → MVP에서는 배치 우선(새벽 배치)으로 운영하고, 필요 시 MarketDataCollector를 통해 시간 단위로 확장한다.

### 비용/노력 영향

- 단일 스택(Spring Boot + PostgreSQL)으로 개발·운영 지식 집중이 가능하다.
- iOS는 Phase 4에 별도 진행하되 REST API를 재사용해 중복 개발을 줄인다.

---

## Alternatives Considered (검토한 대안들)

### 아키텍처
- **마이크로서비스(MSA) 아키텍처** — 확장성·팀 병렬성은 우수하지만 초기 인프라·운영 부담이 크고 개인용 서비스에 과한 설계이므로 기각. Modular Monolith에서 추후 필요 시 전환.
- **Monolithic(모듈 미분리)** — 단순하지만 도메인 경계가 흐려져 추후 분리·유지보수가 어려움. 내부 모듈 분리를 함께 적용.
- **Spring Modulith 미사용, 단순 패키지 분리** — 가벼운 시작이 가능하나 모듈 간 결합 통제가 약함. 초기에는 패키지 기반 모듈 경계로 시작하고 필요 시 Modulith 도입 검토.

### Backend
- **Node.js(Express/NestJS) / Python(FastAPI)** — 생태계 성숙도와 통합 도구(Scheduler·JPA·Security) 측면에서 Spring Boot가 우세하여 선택.

### Database
- **MongoDB** — 스키마 유연성은 좋으나 시계열 지표 조회·관계형 사용자 데이터·트랜잭션 요구에 부적합하여 기각.
- **InfluxDB/TimescaleDB(전용 시계열 DB)** — 대용량 시계열에 유리하지만 초기 규모에서 운영 복잡도가 증가. PostgreSQL로 통합 관리. 필요 시 시계열 전용 확장 검토.

### Web Frontend
- **Vue.js / Svelte** — 가벼운 대안이나 React 기반 차트·컴포넌트 생태계와 인력/에이전트 레퍼런스 측면에서 Next.js+React 우세.
- **순수 React(CSR만)** — SSR/ISR의 성능 이점을 위해 Next.js 채택.

### iOS
- **React Native / Flutter(크로스플랫폼)** — 개발 효율은 좋지만 Native 성능·Push Notification·SwiftUI 생태계 활용 측면에서 Swift+SwiftUI 채택.

### AI 연동
- **특정 LLM Provider 직접 연동** — 모델 전환 시 전면 수정 필요, Provider 종속 리스크로 기각. AI Gateway 패턴 채택.
- **LangChain 등 프레임워크 기반 AI 계층** — 도입 시점에 필요 여부를 재검토하고, 초기에는 가벼운 Gateway 인터페이스로 시작.

### Data Collection
- **전용 배치 파이프라인(Airflow 등)** — 초기 규모에서 과함. Spring Scheduler로 시작하고 복잡도 상승 시 검토.
- **Python 전용 수집 서비스** — 전처리가 복잡해질 경우 Adapter 확장으로 별도 서비스 추가 가능한 구조만 유지.

### 인프라
- **클라우드 매니지드(PostgreSQL RDS, ECS 등)** — 관리 부담은 줄지만 초기 비용·복잡도 증가. 단일 VPS + Docker로 시작하고 필요 시 전환.
- **Kubernetes** — 단일 서버 규모에서 과도한 오버헤드. 배제.

---

## Compliance (준수 사항)

- 프로젝트는 **Modular Monolith 우선**, 불필요한 MSA를 만들지 않는다. (핵심 설계 원칙 1, 2)
- 외부 경제 데이터는 **Raw Data를 보존**한다. (핵심 설계 원칙 3)
- 데이터 수집은 **Source별 Adapter 구조**를 사용한다. (핵심 설계 원칙 4)
- **LLM Provider 비종속 AI Gateway**를 사용한다. (핵심 설계 원칙 5)
- AI 분석은 반드시 **실제 경제 데이터 Context**를 기반으로 한다. (핵심 설계 원칙 6)
- 주요 기술적 의사결정은 **ADR로 기록**한다. (핵심 설계 원칙 7)
- Agent가 생성한 코드는 **테스트와 Review**를 거친다. (핵심 설계 원칙 8)
- Agent 실행 환경은 **Docker로 격리**한다. (핵심 설계 원칙 9)
- **MVP 우선**, 이후 단계별 확장한다. (핵심 설계 원칙 10)
- MVP(Phase 1) 범위: PostgreSQL 설정 → Spring Boot 프로젝트 초기화 → 경제 데이터 Collector(FredCollector, TreasuryCollector 우선) → Dashboard API → Web Dashboard(Next.js) 순서로 진행한다.
- API 키는 환경변수/Secret 관리로 저장하며 소스코드에 커밋하지 않는다.
- 데이터 소스 선정·API 키·유료 플랜·rate limit·실시간/배치 전략은 **사람이 Confirm**한다.
