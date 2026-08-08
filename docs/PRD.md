# PRD — 개인용 AI 거시경제 분석 플랫폼

> **기반 문서:** [docs/PROJECT_SPEC.md](./PROJECT_SPEC.md)
> **버전:** 1.0
> **상태:** Draft
> **작성일:** 2026-08-07

---

## 1. 제품 개요 (Product Overview)

### 1.1 문제 정의
개인 투자자는 거시경제 지표(금리, 유동성, 환율, 원자재 등)를 추적하기 위해 여러 소스(FRED, Treasury, BLS, BEA, 시장 데이터)를 수동으로 방문해야 한다. 지표 간 상관관계와 유동성 환경의 변화가 위험자산에 어떤 영향을 주는지 해석하는 것은 높은 전문성이 필요하며, 일반 LLM 서비스는 최신 실데이터를 반영하지 않아 답변의 신뢰성이 낮다.

### 1.2 솔루션
Web(Next.js)과 iOS(SwiftUI)에서 미국 및 글로벌 거시경제 지표를 통합 모니터링하고, **플랫폼에 저장된 실제 경제 데이터를 Context로** 활용하는 AI 분석(채팅 + 1페이지 리포트)을 제공하는 개인용 플랫폼을 구축한다.

### 1.3 핵심 가치 제안
- **One-stop Monitoring:** 금리/유동성/환율/원자재/거시지표를 한 화면에서 확인
- **Data-grounded AI:** 단순 LLM 지식이 아닌, 수집·저장된 실데이터를 근거로 분석
- **1페이지 리포트:** 복잡한 시장 상황을 읽기 쉬운 형태로 요약하고 이력 관리
- **예정된 이벤트 관리:** CPI, PCE, FOMC, NFP 등 주요 발표일 사전 파악

### 1.4 배경·근거
- 데이터 소스는 대부분 무료 공식 API(FRED, Treasury.gov, BLS, BEA)로 확보 가능
- LLM Provider에 종속되지 않는 AI Gateway 구조로 모델 교체가 자유로움
- Modular Monolith 기반으로 초기 과도한 분산 구조를 피하고 빠른 MVP 완성이 목표

---

## 2. 목표 및 비목표 (Goals & Non-Goals)

### 2.1 Goals
| # | 목표 | 우선순위 |
|---|------|---------|
| G1 | 미국 거시경제 핵심 지표의 정기 수집·저장(원본 Raw Data 보존) | P0 |
| G2 | 대시보드에서 지표의 현재값·이전값·변화율·시계열 차트 제공 | P0 |
| G3 | AI 분석 시 반드시 플랫폼 저장 데이터를 Context로 사용 | P0 |
| G4 | 경제 캘린더로 주요 이벤트(CPI, PCE, FOMC, NFP, 실적) 사전 파악 | P1 |
| G5 | 1페이지 AI 리포트 생성과 이력(History) 관리 | P1 |
| G6 | Web(Next.js)과 iOS(SwiftUI) 모두에서 핵심 기능 제공 | P1 |
| G7 | LLM Provider 비종속 AI Gateway 구축 | P1 |

### 2.2 Non-Goals
- **N1:** 실시간(초 단위) 트레이딩 데이터, 매수/매도 등 투자 실행 기능
- **N2:** 특정 LLM Provider 전용 기능에 종속되는 아키텍처
- **N3:** 초기부터의 MSA(마이크로서비스) 전환
- **N4:** 팀 협업/다중 사용자 워크스페이스, 커뮤니티 기능
- **N5:** 데이터 소스 선택(유료 플랜, API 키 발급)의 자동화 — 사람이 Confirm
- **N6:** 한국/글로벌 주식 개별 종목의 실시간 시세 모니터링(캘린더의 실적 발표일 관리만 포함)

### 2.3 성공 요건(최소 기준)
- Phase 1 MVP에서 FRED·Treasury 수집 데이터 기반 대시보드가 정상 동작
- AI 답변에 사용된 데이터 소스·기간이 투명하게 표시됨

---

## 3. 사용자 페르소나 (User Personas)

### P1. 개인 매크로 트레이더 "김영환" (40대, 주도적 투자자)
- 매일 아침 장단기 금리차, DXY, 유가, 유동성 지표를 확인
- FOMC·CPI 발표 전후 시장 방향을 예측하는 것이 주요 관심사
- 니즈: 최신 지표를 빠르게 확인, "유동성 환경이 위험자산에 우호적인가?" 같은 질문에 데이터 근거 답변
- 사용 패턴: Web 대시보드 하루 1~2회 + 발표일에 캘린더 확인

### P2. AI로 분석을 위임하려는 정보 취약자 "이서연" (30대, 주 1회 사용)
- 직접 해석이 어려워 AI 분석 리포트를 신뢰
- 니즈: 읽기 쉬운 1페이지 리포트, 과거 리포트 이력 비교
- 사용 패턴: 주말에 리포트 생성 후 열람

### P3. 지표 배경지식이 부족한 초보자 "박지훈" (20대, 입문 투자자)
- 니즈: 캘린더로 발표 일정 파악, 복잡한 지표를 AI에게 질문으로 해소
- 사용 패턴: iOS 앱 위주 모바일 사용

### 4.3 권한 모델
- 본 제품은 개인용이므로 사용자 1인의 개인 계정으로 운영
- 다중 사용자 확장은 후속 Phase에서 검토 (Non-Goal)

---

## 4. 기능 요구사항 (Functional Requirements)

### 4.1 Dashboard

**FR-1 금리/통화 지표**
- 미국 장단기 금리차(10Y-2Y Spread), 미국 10년물 국채금리, Fed RRP 잔고, Fed Reserve Balances, 미국 M2 통화량 등 유동성 관련 지표 표시
- 각 지표는 **현재값, 이전값, 변화율(기간별), 시계열 차트** 제공
- 지표 그룹별 카드 레이아웃, 값 강등/약세에 따른 색상 구분(위험 선호/회피 시그널)

**FR-2 환율/원자재**
- WTI·Brent 유가, DXY, USD/KRW, USD/JPY, Gold, Silver, Copper 등 주요 원자재
- FR-1과 동일한 값·변화율·차트 표기 규칙 적용

**FR-3 거시경제 지표**
- CPI, PCE, NFP를 시계열로 제공, 직전 발표치 대비 증감 표시

**FR-4 API**
- `GET /api/indicators` : 지표 목록·현재값·이전값·변화율
- `GET /api/indicators/{code}/series` : 시계열 데이터(기간 필터: 1M/3M/6M/1Y/5Y)
- `GET /api/indicators/{code}/latest` : 최신 단일값

### 4.2 Economic Calendar

**FR-5**
- CPI, PCE, FOMC 금리 결정, NFP 및 주요 경제지표 발표일 관리
- 사용자가 지정한 종목의 실적 발표일 관리
- 캘린더 UI(월/일 단위), 이벤트별 중요도(High/Medium/Low) 표시
- `GET /api/calendar/events?from=&to=`, `POST/PUT/DELETE /api/calendar/events` (사용자 실적 등록용)

### 4.3 AI Chat

**FR-6**
- 자연어 질문 수신, 예: "현재 미국 유동성 환경은 위험자산에 우호적인가?"
- 질문 분석 → 관련 지표 시리즈 조회 → **저장된 실데이터를 Context로** 구성 → LLM 호출
- 답변에 사용된 데이터 소스·지표·기간을 근거로 표시
- 질문/답변 이력 저장(`POST /api/chat`, `GET /api/chat`)

### 4.4 AI Report

**FR-7**
- 아래 섹션을 포함한 1페이지 리포트 생성:
  - Market Overview, 주요 변화(Key Changes), Liquidity, Inflation, Interest Rate, Dollar, Commodities, Risk Factors, AI Conclusion
- 리포트는 DB에 저장하고 과거 리포트 조회·재생성 가능
- `POST /api/reports` (생성), `GET /api/reports` (목록), `GET /api/reports/{id}` (상세)

### 4.5 공통
- **FR-8 인증/인가:** 로그인(회원가입), 세션/JWT 기반 보호, 사용자 설정 저장
- **FR-9 데이터 수집:** Scheduler가 FRED·Treasury 등 외부 API에서 정기 수집 → Raw Data 저장
- **FR-10 사용자 설정:** 알림(발표일 Push) 설정, 선호 지표 고정

---

## 5. 비기능 요구사항 (Non-Functional Requirements)

### 5.1 성능 (Performance)
- 대시보드 첫 로딩 P95 < 3초 (API 응답 + 프론트 렌더링)
- 지표 시계열 API 응답 P95 < 1초 (캐싱 적용)
- AI 답변 최초 토큰까지 < 5초 (스트리밍 응답 지원)
- Scheduler 수집은 실사용 시간대와 충돌하지 않게 새벽 배치 권장

### 5.2 보안 (Security)
- 개인 데이터(질문/답변/리포트)는 인증 사용자에게만 노출
- API 키(FRED 등)는 환경변수/Secret 관리로 저장, 소스코드 커밋 금지
- 통신 암호화(HTTPS), 비밀번호 해시 저장(BCrypt 등), JWT 토큰 관리
- AI 프롬프트 인젝션 방지를 위한 입력 검증·한도 설정

### 5.3 가용성 (Availability)
- VPS 단일 서버 기준 목표 가용성 99% 이상
- 수집 실패 시 재시도(Backoff)와 실패 로그, 다음 스케줄에 자동 복구
- 외부 API rate limit/장애에 격리(Adapter 별 Circuit 처리)

### 5.4 확장성·유지보수성
- Modular Monolith 구조, 데이터 소스별 Adapter 패턴 (FredCollector, TreasuryCollector, BlsCollector, BeaCollector, MarketDataCollector)
- Python Collector/Data Processing으로의 확장 여지 확보
- LLM Provider 교체 가능한 AI Gateway 인터페이스

---

## 6. 데이터 소스 (Data Sources)

| API | 데이터 범위 | 무료/유료 | 빈도 | 수집 Adapter |
|-----|------------|----------|------|-------------|
| FRED | 금리, 10Y-2Y Spread, M2, RRP, Reserve Balances, CPI 등 | 무료 (API 키) | 일배치 | FredCollector |
| Treasury.gov | 국채금리(10Y 등) | 무료 | 일배치 | TreasuryCollector |
| BLS | NFP, CPI 등 고용/물가 | 무료 | 발표 시 배치 | BlsCollector |
| BEA | GDP, PCE | 무료 | 발표 시 배치 | BeaCollector |
| Yahoo/Alpha Vantage/Twelve Data 등 | 환율, 원자재, 지수 | 무료 tier (rate limit) | 분/시간 단위 | MarketDataCollector |

### 6.1 운영 방침
- API 후보는 에이전트가 조사해 선택지를 제시 → **사용자 Confirm**
- API 키 발급·유료 플랜·rate limit 전략은 **사람이 결정**
- 실시간 vs 배치 수집 전략도 **Confirm 필요** (MVP는 배치 우선)
- 외부 응답은 **원본(Raw)을 그대로 보존**하고, 가공 데이터와 분리 저장

### 6.2 데이터 관리
- `Raw Data 보존 → 전처리/정규화 → 지표 계산(Spread 등) → 서비스 제공`
- 이중화: 중복 수집 가능하도록 `source + series + timestamp` 기준 유니크 처리

---

## 7. MVP 범위 (Phase 1) 와 향후 Phase 구분

### Phase 1 (MVP) — 핵심: 데이터 수집 + 대시보드
- [ ] PostgreSQL 설정 및 스키마 초기화
- [ ] Spring Boot 프로젝트 초기화 (Modular Monolith)
- [ ] 경제 데이터 Collector: **FredCollector, TreasuryCollector** 우선 구축
- [ ] Dashboard API (지표 조회·시계열)
- [ ] Web Dashboard (Next.js + TypeScript + React, ECharts/TradingView 검토)
- **완료 기준:** FRED·Treasury 기반 지표가 대시보드에 정상 표시

### Phase 2 — AI Chat
- [ ] AI Chat 기능
- [ ] LLM Gateway (Provider 비종속 인터페이스)
- [ ] 저장 데이터 Context 기반 AI 경제 분석
- **완료 기준:** 실데이터 근거로 답변, 근거 표시 동작

### Phase 3 — AI Report & Calendar
- [ ] AI Report 생성(1페이지) 및 Report History 관리
- [ ] Economic Calendar (경제지표 발표일 + 사용자 실적 일정)

### Phase 4 — iOS & Push
- [ ] iOS 앱 (Swift + SwiftUI): Dashboard, Calendar, AI Chat, Reports, Settings
- [ ] Push Notification (발표일 알림)

### Phase 5 — Advanced
- [ ] Advanced AI Agent
- [ ] Liquidity Score
- [ ] Market Regime 분석
- [ ] 개인화 분석

### 적용 원칙
- **MVP 우선:** Phase 1을 빠르게 완성하고 이후 단계별 확장
- 가능한 작업은 병렬 수행, 모든 Agent는 Git branch/PR 기반 작업
- 각 Phase 산출물(PRD → ADR → Task → 코드)을 Git Repository에 기록

---

## 8. 성공 지표 (Success Metrics)

| 지표 | 측정 방법 | 목표 |
|------|----------|------|
| 데이터 수집 성공률 | 수집 성공 건수 / 총 예약 건수 | ≥ 99% |
| 대시보드 사용 빈도 | 주간 접속 수 | MVP 2주 후 주 3회 이상 |
| AI 답변 품질 | 사용자 피드백(좋아요/싫어요) | 긍정 비율 ≥ 70% |
| 리포트 생성 수 | 주간 생성 건수 | 주 1회 이상 지속 생성 |
| 지표 데이터 신선도 | 수집 최신 시점과 현재 시점 차이 | 24시간 이내 유지 |
| 대시보드 성능 | P95 로딩 시간 | 3초 미만 |

---

## 9. 리스크 및 제약사항 (Risks & Constraints)

| # | 리스크 | 영향 | 완화 방안 |
|---|--------|------|----------|
| R1 | 무료 API rate limit으로 수집 지연·부분 실패 | 데이터 신선도 저하 | Adapter별 재시도/Backoff, 캐싱, 필요 시 유료 tier 사람 결정 |
| R2 | 비공식 API(예: Yahoo Finance)의 안정성·정책 변경 | 데이터 품질 저하 | 공식 API 우선 사용, MarketDataCollector를 다중 소스로 대체 가능 설계 |
| R3 | LLM 환각(데이터 오해석) | AI 신뢰성 저하 | 실제 데이터 Context 주입, 근거 표시, 프롬프트 제약 |
| R4 | 단일 VPS 서버 장애 | 가용성 저하 | Docker 재시작 정책, DB 백업, 필요 시 CI/CD·모니터링 추가 |
| R5 | API 키/비밀 노출 | 보안 사고 | Secret 관리, 코드 커밋 가드(GitGuardian 등) |
| R6 | 데이터 소스별 스키마 불일치 | 통합 비용 증가 | 표준 스키마 + 원본 Raw 보존, 정규화 레이어 |
| R7 | AI 모델/비용 변경 | Provider 종속 리스크 | AI Gateway로 추상화, 모델 전환 용이 |

### 제약사항 (Constraints)
- 초기 인프라: Ubuntu VPS + Docker + PostgreSQL + Hermes + GitHub
- 초기부터 Redis/Vector DB/CI-CD/모니터링을 도입하지 않음 (필요 시 추가)
- 데이터 소스 선정·API 키·유료 결정은 사람이 승인
- iOS 개발은 Phase 4, MVP는 Web 우선

---

## 10. 용어집 (Glossary)

| 용어 | 정의 |
|------|------|
| FRED | 미국 세인트루이스 연준이 운영하는 경제 데이터 서비스 |
| 10Y-2Y Spread | 미국 10년물과 2년물 국채금리 차이, 경기·금리 인하 기대 신호 |
| Fed RRP | 연준 역환매(Rate Reverse Repo) 잔고, 시장 유동성의 일부 지표 |
| Fed Reserve Balances | 연준에 예치된 지급준비금 잔고, 은행권 유동성 지표 |
| M2 | 현금 + 요구불 예금 + 소액 정기 예금을 포함한 통화량 |
| DXY | 미국 달러화 가치 지수(Dollar Index) |
| WTI / Brent | 미국·북해 기준 유가 지표 |
| CPI | 소비자물가지수(Consumer Price Index) |
| PCE | 개인소비지출(Personal Consumption Expenditures), 연준 선호 물가 지표 |
| NFP | 비농업 고용지표(Non-Farm Payrolls) |
| FOMC | 연방공개시장위원회, 금리 결정 회의 |
| Modular Monolith | 단일 배포 단위로 유지하되 내부를 모듈로 분리한 아키텍처 |
| Adapter | 데이터 소스별 상이한 API를 공통 인터페이스로 통합하는 수집 컴포넌트 |
| AI Gateway | LLM Provider와 앱 사이의 추상화 계층 |
| Raw Data | 외부 API에서 받은 원본 데이터(가공 전 보존) |
| ADR | Architecture Decision Record, 기술적 의사결정 기록 |
| Hermes | Agent 운영 플랫폼(에이전트 실행·관리) |
| Orchestrator / Coder Agent | 개발 워크플로우의 계획/관리와 구현 담당 Agent |
