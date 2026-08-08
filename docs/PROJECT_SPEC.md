# 개인용 AI 거시경제 분석 플랫폼 — 프로젝트 명세서

## 1. 제품 목표

개인용 **거시경제 모니터링 + AI 분석 플랫폼**을 구축한다.
Web과 iOS 앱에서 미국 및 글로벌 거시경제 지표를 한눈에 모니터링하고, 사용자가 AI에게 해당 데이터를 기반으로 질문하면 분석 결과를 제공한다.
분석 결과는 읽기 쉬운 **1페이지 AI 리포트**로 생성하고 이력을 저장한다.

---

## 2. 핵심 기능

### Dashboard
주요 지표를 한 화면에서 모니터링한다.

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
- USD/KRW
- USD/JPY
- 금 (Gold)
- 은 (Silver)
- 구리 (Copper)
- 주요 국제 원자재 가격

**거시경제 지표:**
- CPI (소비자물가지수)
- PCE (개인소비지출)
- NFP (비농업 고용지표)

각 지표는 현재값, 이전값, 변화율, 시계열 차트 등을 제공한다.

### Economic Calendar
주요 이벤트의 발표일을 관리한다.
- CPI, PCE, FOMC 금리 결정, NFP
- 주요 경제지표 발표
- 사용자가 지정한 종목의 실적 발표일

### AI Chat
사용자가 자연어로 질문한다.
예: "현재 미국 유동성 환경은 위험자산에 우호적인가?"
AI는 최신 저장 데이터와 과거 데이터를 조회하여 분석한다.
단순한 일반 LLM 답변이 아니라 **플랫폼에 저장된 실제 경제 데이터를 Context로 제공하여 분석**하도록 한다.

### AI Report
AI 분석 결과를 1페이지 형태로 요약한다.
- Market Overview
- 주요 변화
- Liquidity
- Inflation
- Interest Rate
- Dollar
- Commodities
- Risk Factors
- AI Conclusion

생성된 보고서는 DB에 저장하고 과거 리포트를 조회할 수 있도록 한다.

---

## 3. 기술 스택

### Backend: Java + Spring Boot
- REST API
- 인증/인가
- 사용자 설정
- 경제 데이터 조회
- AI Gateway
- Report 관리
- Scheduler
- 외부 API 연동

### DB: PostgreSQL
- 원본 경제 데이터와 가공 데이터, 사용자 데이터, 질문/답변, 리포트 등을 저장
- 필요하면 pgvector를 사용하여 AI Knowledge 검색 지원

### Data Collector
초기에는 Spring Scheduler를 우선 사용한다.

```
Scheduler → External Economic API → Raw Data → PostgreSQL
```

수집 대상 API는 데이터 소스별로 Adapter 구조를 사용한다:
- FredCollector
- TreasuryCollector
- BlsCollector
- BeaCollector
- MarketDataCollector

데이터 분석/전처리가 복잡해질 경우 Python Collector/Data Processing Service를 별도로 추가할 수 있도록 확장성을 고려한다.

### Web: Next.js + TypeScript + React
- 대시보드와 AI Chat, Report UI를 구현
- 차트는 ECharts 또는 TradingView 계열을 검토

### iOS: Swift + SwiftUI
- Backend REST API를 사용하는 Native iOS 앱
- 주요 화면: Dashboard, Calendar, AI Chat, Reports, Settings

---

## 4. AI Architecture

AI는 특정 모델에 강하게 결합하지 않는다.

```
Application → AI Gateway → LLM Provider
```

현재 사용 가능한 모델:
- Xiaomi MiMo v2.5 Pro
- GLM 5.2
- GLM 5-Turbo

### AI 역할 분리

**Orchestrator:**
- 요구사항 분석, Task 분해, 진행상황 관리, 결과 통합, 최종 검토
- 시스템 아키텍처, DDD/Bounded Context, DB 설계, API 설계, ADR, 기술적 의사결정

**Coder Agent:**
- Spring Boot, PostgreSQL, API, Scheduler, 테스트
- Next.js, React, Dashboard, Chart, UX
- OpenCode에 코드 작성 위임, 테스트, 코드 리뷰
- 요구사항 검증, 아키텍처 일관성 검증

---

## 5. Agent 개발 환경

Agent 운영 플랫폼은 **Hermes** 사용한다.
현재 목표는 기존 Agent Runtime을 이용하여 AI 개발팀을 구성하여 개발하는 것이다.

```
Ubuntu Server → Docker → Hermes → Multiple Agents
```

Agent에게 필요한 개발 도구를 Docker 환경에 제공한다:
- Java, Gradle/Maven
- Node.js, Python
- Git, Docker CLI
- Testing Tools

Agent는 Git Repository를 공유 작업 공간으로 사용한다.

---

## 6. 개발 Workflow

```
User → Orchestrator → Coder → OpenCode → Implementation → QA/Review → Fix → Integration Test → Deploy
```

가능한 작업은 병렬로 수행한다.
모든 Agent는 Git branch/PR 기반으로 작업하도록 한다.

---

## 7. 인프라

초기에는 과도한 분산 시스템을 피한다.

```
Ubuntu VPS + Docker + PostgreSQL + Hermes + GitHub
```

필요해질 경우 Redis, Vector DB, CI/CD, Monitoring 등을 추가한다.
- CI/CD: GitHub Actions
- 배포: Docker 기반

---

## 8. 핵심 설계 원칙

1. **Modular Monolith 우선**
2. DDD를 적용하되 초기부터 불필요한 MSA를 만들지 않는다.
3. 외부 경제 데이터는 Raw Data를 보존한다.
4. 데이터 수집 Source별 Adapter 구조를 사용한다.
5. LLM Provider에 종속되지 않는 AI Gateway를 사용한다.
6. AI 분석은 반드시 실제 경제 데이터 Context를 기반으로 한다.
7. 모든 주요 기술적 의사결정은 ADR로 기록한다.
8. Agent가 생성한 코드는 반드시 테스트와 Review를 거친다.
9. Agent 실행 환경은 Docker로 격리한다.
10. 초기 MVP는 빠르게 완성하고 이후 확장한다.

---

## 9. MVP 우선순위

### Phase 1 (MVP)
- PostgreSQL 설정
- Spring Boot 프로젝트 초기화
- 경제 데이터 Collector (FRED, Treasury 등)
- Dashboard API
- Web Dashboard (Next.js)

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

## 10. 데이터 소스 API 후보

| API | 데이터 범위 | 무료/유료 | 비고 |
|-----|------------|----------|------|
| FRED | 금리, M2, GDP, CPI 등 | 무료 (API 키 필요) | 미국 연준 공식 데이터 |
| Alpha Vantage | 주식, 환율, 원자재 | 무료 tier 있음 | rate limit 있음 |
| Yahoo Finance | 시장 데이터 | 무료 (非공식) | 비공식 API |
| Polygon | 주식, 환율 | 무료 tier | 실시간 데이터 |
| Twelve Data | 주식, 환율, 원자재 | 무료 tier | |
| Treasury.gov | 국채금리 | 무료 | 미국 재무부 공식 |
| BLS | 고용, CPI | 무료 | 노동통계국 |
| BEA | GDP, PCE | 무료 | 경제분석국 |

**운영 방침:**
- 에이전트가 API 후보를 조사하고 선택지를 제시 → 사용자 Confirm
- API 키 발급, rate limit, 유료 플랜은 사람이 결정
- 실시간 vs 배치 수집 전략도 Confirm 필요

---

*Orchestrator는 위 요구사항을 기반으로 PRD → Architecture/ADR → Kanban Task → Agent Assignment 순서로 개발을 진행하고, 각 단계의 산출물을 Git Repository에 지속적으로 기록한다.*
