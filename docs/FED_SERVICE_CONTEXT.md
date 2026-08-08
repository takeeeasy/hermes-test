# FED SERVICE — 프로젝트 컨텍스트

## 프로젝트 개요

**FED SERVICE**는 개인용 거시경제 모니터링 + AI 분석 플랫폼이다.
Web과 iOS 앱에서 미국 및 글로벌 거시경제 지표를 한눈에 모니터링하고, 사용자가 AI에게 해당 데이터를 기반으로 질문하면 분석 결과를 1페이지 AI 리포트로 제공한다.

---

## 1. 제품 목표

- 미국 및 글로벌 거시경제 지표를 실시간/배치로 모니터링
- 사용자 자연어 질문에 기반한 AI 분석 제공
- 분석 결과를 1페이지 리포트로 생성 및 이력 저장
- Web + iOS 앱 지원

---

## 2. 핵심 기능

### Dashboard
주요 지표를 한 화면에서 모니터링. 각 지표는 현재값, 이전값, 변화율, 시계열 차트를 제공.

**금리/통화 지표:**
- 미국 장단기 금리차 (10Y-2Y Spread)
- 미국 10년물 국채금리
- Fed RRP 잔고
- Fed Reserve Balances
- 미국 M2 등 통화량
- 미국 전체 유동성 관련 지표

**환율/원자재:**
- 국제유가 (WTI, Brent)
- Dollar Index (DXY)
- USD/KRW, USD/JPY
- 금, 은, 구리
- 주요 국제 원자재 가격

**거시경제 지표:**
- CPI, PCE, NFP

### Economic Calendar
- CPI, PCE, FOMC 금리 결정, NFP 발표일
- 주요 경제지표 발표일
- 사용자 지정 종목 실적 발표일

### AI Chat
사용자가 자연어로 질문. 플랫폼에 저장된 실제 경제 데이터를 Context로 제공하여 분석.
예: "현재 미국 유동성 환경은 위험자산에 우호적인가?"

### AI Report
1페이지 형태 요약 보고서:
- Market Overview, 주요 변화, Liquidity, Inflation, Interest Rate, Dollar, Commodities, Risk Factors, AI Conclusion
- DB 저장 및 과거 리포트 조회 가능

---

## 3. 기술 스택

### Backend
- **Java 17 + Spring Boot 3.x**
- Modular Monolith 아키텍처
- REST API, 인증/인가, 스케줄러, 외부 API 연동

### DB
- **PostgreSQL**
- Raw Data 보존 (JSONB)
- pgvector (AI Knowledge 검색 지원)

### Data Collector
- Spring Scheduler 기반
- 데이터 소스별 **Adapter 패턴**:
  - FredCollector
  - TreasuryCollector
  - BlsCollector
  - BeaCollector
  - MarketDataCollector
- 향후 Python Collector 확장 가능

### Web
- **Next.js 14 + TypeScript + React**
- Tailwind CSS
- 차트: ECharts 또는 TradingView 계열

### iOS
- **Swift + SwiftUI**
- Native iOS 앱, Backend REST API 연동

---

## 4. AI Architecture

```
Application → AI Gateway → LLM Provider
```

LLM Provider에 종속되지 않는 AI Gateway 패턴.

**사용 가능한 모델:**
- Xiaomi MiMo v2.5 Pro
- GLM 5.2
- GLM 5-Turbo

### Agent 역할 분리

**Orchestrator:**
- 요구사항 분석, Task 분해, 진행상황 관리
- 시스템 아키텍처, DDD, DB/API 설계, ADR
- 기술적 의사결정

**Coder Agent:**
- Spring Boot, PostgreSQL, API, Scheduler, 테스트
- Next.js, React, Dashboard, Chart, UX
- OpenCode CLI로 코드 작성 위임

---

## 5. 개발 환경

```
Ubuntu Server → Docker → Hermes Agent → Multiple Agents
```

**Agent 도구:**
- Java, Gradle/Maven
- Node.js, Python
- Git, Docker CLI, Testing Tools

**공유 작업 공간:** Git Repository (`/workspace/coder/fed-service`)

---

## 6. 개발 Workflow

```
User → Orchestrator → Coder → OpenCode → Implementation → QA/Review → Fix → Integration Test → Deploy
```

- 병렬 작업 가능
- Git branch/PR 기반 작업
- 모든 주요 결정은 ADR로 기록

---

## 7. 인프라

```
Ubuntu VPS + Docker + PostgreSQL + Hermes + GitHub
```

- CI/CD: GitHub Actions
- 배포: Docker 기반
- 필요시 Redis, Vector DB, Monitoring 추가

---

## 8. 핵심 설계 원칙

1. **Modular Monolith 우선** (MSA 지양)
2. DDD 적용, 데이터 수집 Source별 Adapter 구조
3. 외부 경제 데이터는 Raw Data 보존
4. LLM Provider에 종속되지 않는 AI Gateway
5. AI 분석은 반드시 실제 경제 데이터 Context 기반
6. 모든 주요 기술적 의사결정은 ADR로 기록
7. Agent가 생성한 코드는 반드시 테스트와 Review를 거침
8. Agent 실행 환경은 Docker로 격리
9. 초기 MVP는 빠르게 완성하고 이후 확장

---

## 9. MVP 우선순위

### Phase 1 ✅ (완료)
- PostgreSQL 설정
- Spring Boot 프로젝트 초기화
- 경제 데이터 Collector (FRED)
- Dashboard API
- Web Dashboard (Next.js)
- 아키텍처 설계 문서 (PRD, ADR, ARCHITECTURE, DB_SCHEMA, API_DESIGN)

### Phase 2
- AI Chat 기능
- LLM Gateway 구현
- AI 경제 분석 기능

### Phase 3
- AI Report 생성
- Report History 관리
- Economic Calendar

### Phase 4
- iOS 앱 개발
- Push Notification

### Phase 5
- Advanced AI Agent
- Liquidity Score
- Market Regime 분석
- 개인화 분석

---

## 10. 데이터 소스 API 전략

### 핵심 원칙

API를 무작정 많이 붙이기보다, **공식 데이터 소스를 중심으로 6~8개 정도로 시작**한다.
이 서비스의 핵심은 "경제 데이터를 많이 모으는 것"이 아니라,
**FRED + Fed + Treasury + BLS + BEA 등의 공식 데이터를 하나의 정규화된 DB에 모아서 AI가 서로 연결해서 해석할 수 있게 만드는 것**이다.

### API 상세

#### 1. FRED (1순위 — 핵심 데이터 허브)

거의 핵심 데이터 허브로 사용.

**가져올 수 있는 데이터:**
- 미국 10Y / 2Y 금리, 장단기 금리차
- M2, Fed Funds Rate
- RRP, Reserve Balances
- Fed Balance Sheet 관련 지표
- 달러 인덱스, USD/JPY 등
- CPI/PCE 등 일부 경제지표
- 다양한 경기지표

**API 방식:** Series observation API로 시계열 값 조회, 검색 API로 series 검색

#### 2. Federal Reserve API / H.4.1

RRP와 Reserve Balances를 정확하게 관리할 때 중요.

**H.4.1 데이터:**
- Reserve Balances, Fed Balance Sheet
- Reserve Bank Credit, Treasury securities
- 기타 Fed 자산/부채

**운영 방침:** 처음에는 FRED를 우선 사용하고, 원천 데이터가 필요한 항목만 Fed 직접 수집

#### 3. U.S. Treasury / Fiscal Data API

TGA + RRP + Reserve Balances + Liquidity 분석에 필요.

**데이터:**
- Treasury 금리, 국채 발행/잔액
- Treasury General Account (TGA)
- 미국 정부 부채, 재정 데이터

#### 4. BLS API (노동/물가)

미국 노동/물가 데이터 담당. 공개 API.

**데이터:** CPI, PPI, 실업률, 고용, 임금, Employment

#### 5. BEA API (PCE/GDP)

PCE와 GDP 때문에 필요.

**데이터:** PCE, Core PCE, GDP, Personal Income, Personal Spending, Corporate Profits, GDI

#### 6. EIA API (에너지)

에너지 가격/생산 데이터.

**데이터:** WTI, Brent, 원유 재고, 휘발유, 천연가스, 석유 생산량

#### 7. 금융시장 가격 API

FRED만으로는 부족한 시장 가격 데이터. **시장 데이터 전문 API 1개 선택.**

**필요 데이터:**
- 원자재: Gold, Silver, Copper, WTI, Brent
- 환율: DXY, USD/KRW, USD/JPY
- 사용자 지정 종목: AAPL, NVDA, MSFT, TSLA 등
- 현재가, 과거가, 거래량, 시가총액, 실적 발표일

**후보:** Polygon, Alpha Vantage, Twelve Data, Finnhub (하나 선택)

#### 8. 경제 일정 / Earnings Calendar

- 경제지표 발표일: FRED release dates API 활용
- 기업 실적 발표일: 별도 금융 데이터 API

### 데이터 수집 구조

```
                Data Collector
                      │
       ┌──────────────┼──────────────┐
       ↓              ↓              ↓
     FRED            Fed          Treasury
       │              │              │
       ├──────────────┼──────────────┤
       ↓
      BLS → BEA → EIA
       ↓
 Market Data API
       ↓
   PostgreSQL
```

**Spring Adapter:** FredCollector, FedCollector, TreasuryCollector, BlsCollector, BeaCollector, EiaCollector, MarketDataCollector

### MVP 티어 전략

| 티어 | API | 비고 |
|------|-----|------|
| Tier 1 (필수) | FRED + BLS + BEA + Treasury | MVP에서 반드시 |
| Tier 2 (시장) | Market Data API 1개 | Polygon 등 비교 후 선택 |
| Tier 3 (에너지) | EIA | 국제유가 필요시 |
| Tier 4 (확장) | Earnings / 뉴스 / 기타 | 이후 확장 |

### 핵심 설계 과제

API 자체보다 **`EconomicData`를 어떻게 표준화해서 저장할 것인지**가 가장 중요한 설계 문제.

예: AI가 "최근 유동성 환경이 위험자산에 우호적인가?" → M2 + RRP + Reserve Balances + TGA + Fed Balance Sheet + 10Y + DXY + Oil 한꺼번에 조회 분석

---

## 11. 프로젝트 구조


```
/workspace/coder/fed-service/
├── docs/                          ← 설계 문서
│   ├── PRD.md
│   ├── ARCHITECTURE.md
│   ├── DB_SCHEMA.md
│   ├── API_DESIGN.md
│   └── ADR/
│       └── 001-project-init.md
├── macro-platform/                ← Spring Boot 백엔드
│   ├── build.gradle
│   ├── docker-compose.yml
│   └── src/
│       ├── main/java/com/example/macroai/
│       │   ├── data_collection/   ← 데이터 수집 (Adapter 패턴)
│       │   ├── market_data/       ← 시장 데이터
│       │   ├── ai_analysis/       ← AI 분석
│       │   ├── report/            ← 리포트
│       │   ├── user_settings/     ← 사용자 설정
│       │   └── notification_calendar/ ← 알림/캘린더
│       └── main/resources/
│           ├── application.yml
│           └── db/migration/      ← Flyway 마이그레이션
└── macro-web/                     ← Next.js 프론트엔드
    ├── src/
    │   ├── app/
    │   └── components/
    │       └── layout/            ← AppShell, Header, Sidebar
    ├── next.config.js
    └── tailwind.config.ts
```

---

*이 문서는 Orchestrator와 Coder가 프로젝트 작업 시 참조하는 컨텍스트 문서입니다.*
