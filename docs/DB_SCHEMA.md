# PostgreSQL 데이터베이스 스키마 설계서 (DB Schema)

> **기반 문서:** [PROJECT_SPEC.md](./PROJECT_SPEC.md), [PRD.md](./PRD.md), [ARCHITECTURE.md](./ARCHITECTURE.md), [ADR-001](./ADR/001-project-init.md)
> **버전:** 1.0
> **상태:** Draft
> **작성일:** 2026-08-07

---

## 1. 데이터베이스 설계 원칙

### 1.1 Raw Data 보존 원칙

- 외부 API(FRED, Treasury, BLS, BEA, Market Data)에서 수신한 **원본 응답은 `col_raw_observations`에 JSON(JSONB)으로 그대로 보존**한다.
- Raw 데이터와 정제·가공 데이터(`mkt_indicator_series`)는 **물리적으로 분리된 테이블**로 관리하며, Raw가 변경되더라도 가공 데이터는 별도 재처리 이력으로 관리한다.
- 수집 원본은 `source_code + series_code + fetched_at` 유니크 제약으로 **동일 수집 시점의 중복 저장을 방지**(멱등성)한다.
- 분석·재가공·감사 시 Raw → 정제 파이프라인을 재실행할 수 있도록 **수집 작업(`col_collection_jobs`)과 원본을 연결**한다.

### 1.2 정규화/비정규화 기준

| 구분 | 기준 | 적용 예 |
|------|------|---------|
| **정규화 (기본)** | 도메인 엔티티·마스터 데이터는 3NF 수준으로 정규화, 외래키로 관계를 유지 | `mkt_indicators`, `usr_users`, `ai_chat_sessions` |
| **비정규화 (신중히)** | ① 자주 함께 조회되는 파생·집계 값, ② 변경 빈도가 낮아 실시간 동기화가 필요 없는 값 | `mkt_indicator_latest`(최신값 캐시), `mkt_indicator_series.prev_value` |
| **JSONB 보존** | 구조가 가변적이거나 원본 보존이 목적인 데이터 | `col_raw_observations.raw_payload`, 설정·메타데이터 |
| **캐시 산출 방식** | 대시보드에서 자주 계산되는 기간별 변화율은 `mkt_indicator_latest`에 사전 계산해 저장 | 1M/3M/6M/1Y/5Y 변화율 |

> **캐시 일관성:** `mkt_indicator_latest`는 시계열 데이터가 갱신(Upsert)될 때 **트랜잭션 내에서 함께 갱신**하거나, 수집 완료 후 배치로 재계산한다. 항상 정합성을 보장하는 것은 시계열(`mkt_indicator_series`)이며, 캐시는 성능 최적화 수단으로만 사용한다.

### 1.3 명명 규칙

- **테이블:** `{bounded_context_prefix}_{entity_snake_case}` 복수형 사용
- **컬럼:** 소문자 `snake_case`, 단수형
- **PK:** `id` (BIGINT, Identity) — 대부분의 테이블
- **FK:** `{참조테이블 단수명}_id` (예: `user_id`), 코드성 FK는 `{접두사}_code`
- **시계열 기준 컬럼:** `observed_at` (데이터 기준시각), `fetched_at` (수집시각)
- **시간:** 항상 `timestamptz` (UTC 저장, 조회 시 타임존 변환)
- **금액/비율:** `numeric(18,6)` 고정 소수점 (부동소수점 금지)
- **가변 구조:** `jsonb`
- **Bounded Context 테이블 접두사**

| Context | 접두사 | 테이블 |
|---------|--------|--------|
| Data Collection | `col_` | `col_data_sources`, `col_raw_observations`, `col_collection_jobs`, `col_collection_schedules` |
| Market Data | `mkt_` | `mkt_indicators`, `mkt_indicator_series`, `mkt_indicator_latest` |
| AI Analysis | `ai_` | `ai_chat_sessions`, `ai_chat_messages`, `ai_context_snapshots` |
| Report | `rpt_` | `rpt_reports`, `rpt_report_sections` |
| User & Settings | `usr_` | `usr_users`, `usr_user_settings`, `usr_watchlist` |
| Calendar/Notification | `cal_` | `cal_economic_events` |

> **주의:** 각 Bounded Context의 테이블은 접두사로 물리적 이름이 격리되며, **다른 Context가 타 Context 테이블에 직접 접근하지 않는다.** (ARCHITECTURE.md §3.1 DB 격리 규칙). 코드상 접근은 각 모듈의 Repository를 통해서만 수행한다.

---

## 2. 테이블 설계

> 아래 설계는 초안(Draft)이며, Spring Boot + Flyway 마이그레이션으로 최종 반영한다. `*`는 필수값(Not Null), 컬럼의 `nullable`은 별도 명시가 없으면 nullable이다.

---

### 2.1 Data Collection Context

#### `col_data_sources` — 데이터 소스 정의

외부 경제 데이터 소스(FRED, Treasury, BLS, BEA, MARKET)의 마스터 정의. Adapter가 이 테이블 기준으로 활성화/비활성화된다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 소스 식별자 |
| `code` | VARCHAR(32) | UNIQUE, NOT NULL | 소스 코드 (`FRED`, `TREASURY`, `BLS`, `BEA`, `MARKET`) |
| `name` | VARCHAR(100) | NOT NULL | 소스 이름 (예: FRED) |
| `description` | TEXT | | 소스 설명 |
| `api_base_url` | VARCHAR(255) | | API 베이스 URL |
| `rate_limit_config` | JSONB | | rate limit 설정 (요청/분, 재시도 정책 등) |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT true | 활성 여부 (실패 반복 시 Circuit으로 비활성화 가능) |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `col_data_sources_pkey (id)`
- UNIQUE: `uk_col_data_sources_code (code)`

---

#### `col_raw_observations` — 원본 관측 데이터 (모든 소스의 Raw)

외부 API에서 받은 **원본 응답 그대로를 보존**하는 핵심 Raw 테이블. 가공 전 데이터이므로 스키마 변경 없이 JSONB로 보존한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 원본 관측 식별자 |
| `source_code` | VARCHAR(32) | NOT NULL, FK → `col_data_sources.code` | 수집 소스 코드 |
| `series_code` | VARCHAR(64) | NOT NULL | 소스 기준 시리즈 코드 (예: FRED `DGS10`) |
| `observed_at` | TIMESTAMPTZ | NOT NULL | 데이터 기준시각 (소스가 보고한 관측 일자) |
| `fetched_at` | TIMESTAMPTZ | NOT NULL | 수집 실행 시각 |
| `raw_payload` | JSONB | NOT NULL | **외부 API 원본 응답 (JSON 원문)** |
| `collection_job_id` | BIGINT | FK → `col_collection_jobs.id` | 수집 작업 이력 연결 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 저장 시각 |

**인덱스**
- PK: `col_raw_observations_pkey (id)`
- UNIQUE: `uk_col_raw_observations_fetch (source_code, series_code, fetched_at)` — 동일 수집 시각 중복 방지(멱등성)
- INDEX: `idx_col_raw_observations_series (source_code, series_code, observed_at DESC)` — 시리즈별 원본 조회
- INDEX: `idx_col_raw_observations_job (collection_job_id)`

**외래키 관계**
- `source_code` → `col_data_sources.code`
- `collection_job_id` → `col_collection_jobs.id`

---

#### `col_collection_jobs` — 수집 작업 이력

스케줄러가 실행한 1회 수집 작업의 성공/실패/재시도 이력을 기록한다. 운영 모니터링과 재처리 트리거의 근거가 된다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 작업 식별자 |
| `source_code` | VARCHAR(32) | NOT NULL, FK → `col_data_sources.code` | 수집 소스 |
| `schedule_id` | BIGINT | FK → `col_collection_schedules.id` | 실행된 스케줄 정의 |
| `status` | VARCHAR(20) | NOT NULL | `PENDING` / `RUNNING` / `SUCCESS` / `RETRYING` / `FAILED` / `SKIPPED` |
| `retry_count` | INTEGER | NOT NULL, DEFAULT 0 | 재시도 횟수 |
| `started_at` | TIMESTAMPTZ | | 시작 시각 |
| `finished_at` | TIMESTAMPTZ | | 종료 시각 |
| `duration_ms` | BIGINT | | 소요 시간 (ms) |
| `raw_count` | INTEGER | | 저장된 원본 건수 |
| `error_message` | TEXT | | 실패 원인 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |

**인덱스**
- PK: `col_collection_jobs_pkey (id)`
- INDEX: `idx_col_collection_jobs_source_time (source_code, started_at DESC)`
- INDEX: `idx_col_collection_jobs_status (status)` — 미완료 작업 조회
- INDEX: `idx_col_collection_jobs_schedule (schedule_id)`

**외래키 관계**
- `source_code` → `col_data_sources.code`
- `schedule_id` → `col_collection_schedules.id`

---

#### `col_collection_schedules` — 수집 스케줄 정의

소스·시리즈 단위 수집 주기(크론), 활성 여부, 실행 이력 포인터를 관리한다. 스케줄러는 이 테이블을 기준으로 다음 실행 대상을 결정한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 스케줄 식별자 |
| `source_code` | VARCHAR(32) | NOT NULL, FK → `col_data_sources.code` | 수집 소스 |
| `series_code` | VARCHAR(64) | | 대상 시리즈 (NULL이면 소스 전체) |
| `cron_expression` | VARCHAR(64) | NOT NULL | 크론식 (예: `0 0 2 * * *`) |
| `timezone` | VARCHAR(64) | NOT NULL, DEFAULT 'UTC' | 크론 기준 타임존 |
| `enabled` | BOOLEAN | NOT NULL, DEFAULT true | 활성 여부 |
| `last_run_at` | TIMESTAMPTZ | | 마지막 실행 시각 |
| `next_run_at` | TIMESTAMPTZ | | 다음 실행 예정 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `col_collection_schedules_pkey (id)`
- UNIQUE: `uk_col_collection_schedules (source_code, series_code)`
- INDEX: `idx_col_collection_schedules_next_run (next_run_at)` — 스케줄러 대상 조회

**외래키 관계**
- `source_code` → `col_data_sources.code`

---

### 2.2 Market Data Context

#### `mkt_indicators` — 지표 메타데이터 정의

대시보드·AI에 노출되는 지표의 마스터. `is_derived`가 true면 `base_series_codes`의 파생 지표(예: 10Y-2Y Spread)로 계산된다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 지표 식별자 |
| `code` | VARCHAR(64) | UNIQUE, NOT NULL | 지표 코드 (예: `SPREAD_10Y_2Y`, `DXY`, `WTI`, `CPI`) |
| `name` | VARCHAR(200) | NOT NULL | 지표 이름 (예: "미국 10Y-2Y 금리차") |
| `group_code` | VARCHAR(32) | NOT NULL | 지표 그룹 — `RATE_MONEY`(금리/통화), `FX_COMMODITY`(환율/원자재), `MACRO`(거시경제) |
| `unit` | VARCHAR(32) | NOT NULL | 단위 — `PERCENT`(%), `PCT_CHG`, `INDEX`, `USD`, `NONE` |
| `source_code` | VARCHAR(32) | FK → `col_data_sources.code` | 원천 소스 (파생 지표는 NULL) |
| `series_ref` | VARCHAR(64) | | 소스 기준 시리즈 코드 (예: FRED `DGS10`) |
| `is_derived` | BOOLEAN | NOT NULL, DEFAULT false | 파생 지표 여부 |
| `base_series_codes` | JSONB | | 파생 계산식 구성 (예: `["DGS10", "DGS2"]`) — `is_derived = true` |
| `description` | TEXT | | 지표 설명 |
| `display_order` | INTEGER | NOT NULL, DEFAULT 0 | 그룹 내 표시 순서 |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT true | 노출 여부 |
| `metadata` | JSONB | | 확장 메타데이터 (색상, 시그널 방향 등) |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `mkt_indicators_pkey (id)`
- UNIQUE: `uk_mkt_indicators_code (code)`
- INDEX: `idx_mkt_indicators_group (group_code, display_order)` — 대시보드 그룹 조회

**외래키 관계**
- `source_code` → `col_data_sources.code`

---

#### `mkt_indicator_series` — 지표 시계열 데이터 (정제된 데이터)

Raw에서 정규화·가공된 시계열 포인트. 대시보드 시계열 차트와 AI Context의 1차 데이터 소스. `(indicator_code, observed_at)` 유니크로 멱등 Upsert한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 포인트 식별자 |
| `indicator_code` | VARCHAR(64) | NOT NULL, FK → `mkt_indicators.code` | 지표 코드 |
| `observed_at` | TIMESTAMPTZ | NOT NULL | 데이터 기준시각 (관측 일자) |
| `value` | NUMERIC(18,6) | NOT NULL | 정규화된 값 |
| `prev_value` | NUMERIC(18,6) | | 직전 관측 값 (조회 성능용 비정규화) |
| `change` | NUMERIC(18,6) | | 절대 변화량 = value − prev_value |
| `change_pct` | NUMERIC(18,6) | | 변화율(%) = (value / prev_value − 1) × 100 |
| `source_code` | VARCHAR(32) | FK → `col_data_sources.code` | 원천 소스 (파생 지표는 NULL) |
| `metadata` | JSONB | | 확장 정보 (개정 여부, 어노테이션 등) |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 저장 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `mkt_indicator_series_pkey (id)`
- UNIQUE: `uk_mkt_indicator_series (indicator_code, observed_at)` — 멱등 Upsert 기준
- INDEX: `idx_mkt_indicator_series_range (indicator_code, observed_at DESC)` — 기간 필터(1M/3M/6M/1Y/5Y) 조회

**외래키 관계**
- `indicator_code` → `mkt_indicators.code`
- `source_code` → `col_data_sources.code`

---

#### `mkt_indicator_latest` — 지표 최신값 캐시

대시보드 카드(현재값·이전값·변화율)를 즉시 제공하기 위한 비정규화 캐시. 시계열 Upsert 시 함께 갱신된다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 캐시 식별자 |
| `indicator_code` | VARCHAR(64) | UNIQUE, NOT NULL, FK → `mkt_indicators.code` | 지표 코드 |
| `latest_value` | NUMERIC(18,6) | NOT NULL | 최신 값 |
| `latest_observed_at` | TIMESTAMPTZ | NOT NULL | 최신 값의 기준시각 |
| `prev_value` | NUMERIC(18,6) | | 직전 값 |
| `change` | NUMERIC(18,6) | | 최근 변화량 |
| `change_pct` | NUMERIC(18,6) | | 최근 변화율(%) |
| `change_1m` | NUMERIC(18,6) | | 1개월 변화율(%) |
| `change_3m` | NUMERIC(18,6) | | 3개월 변화율(%) |
| `change_6m` | NUMERIC(18,6) | | 6개월 변화율(%) |
| `change_1y` | NUMERIC(18,6) | | 1년 변화율(%) |
| `change_5y` | NUMERIC(18,6) | | 5년 변화율(%) |
| `snapshot_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 캐시 산출 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 갱신 시각 |

**인덱스**
- PK: `mkt_indicator_latest_pkey (id)`
- UNIQUE: `uk_mkt_indicator_latest (indicator_code)` — 지표당 1건 보장
- INDEX: `idx_mkt_indicator_latest_group (latest_observed_at DESC)` — 대시보드 전체 조회 시 정렬

**외래키 관계**
- `indicator_code` → `mkt_indicators.code`

---

### 2.3 AI Analysis Context

#### `ai_chat_sessions` — 채팅 세션

사용자와 AI의 대화 세션 마스터.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 세션 식별자 |
| `user_id` | BIGINT | NOT NULL, FK → `usr_users.id` | 소유 사용자 |
| `title` | VARCHAR(200) | | 세션 제목 (첫 질문 기반 자동 생성) |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'ACTIVE' | `ACTIVE` / `CLOSED` |
| `model_name` | VARCHAR(64) | | 사용 모델 (예: `glm-5.2`) |
| `last_message_at` | TIMESTAMPTZ | | 마지막 메시지 시각 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `ai_chat_sessions_pkey (id)`
- INDEX: `idx_ai_chat_sessions_user (user_id, updated_at DESC)` — 사용자별 최근 세션 목록

**외래키 관계**
- `user_id` → `usr_users.id`

---

#### `ai_chat_messages` — 채팅 메시지

질문/답변 메시지. 답변은 사용된 데이터 근거(`evidence`)와 컨텍스트 스냅샷을 연결해 **근거 추적성**을 보장한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 메시지 식별자 |
| `session_id` | BIGINT | NOT NULL, FK → `ai_chat_sessions.id` | 소속 세션 |
| `role` | VARCHAR(20) | NOT NULL | `USER` / `ASSISTANT` / `SYSTEM` |
| `content` | TEXT | NOT NULL | 메시지 본문 |
| `context_snapshot_id` | BIGINT | FK → `ai_context_snapshots.id` | 답변에 사용된 데이터 컨텍스트 스냅샷 |
| `evidence` | JSONB | | 근거 요약 (사용 지표·기간·소스) — 조회용 비정규화 |
| `tokens_in` | INTEGER | | 입력 토큰 수 |
| `tokens_out` | INTEGER | | 출력 토큰 수 |
| `feedback` | SMALLINT | | 사용자 피드백 (−1 싫어요 / 0 / 1 좋아요) |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |

**인덱스**
- PK: `ai_chat_messages_pkey (id)`
- INDEX: `idx_ai_chat_messages_session (session_id, created_at)` — 세션 메시지 순서 조회

**외래키 관계**
- `session_id` → `ai_chat_sessions.id`
- `context_snapshot_id` → `ai_context_snapshots.id`

---

#### `ai_context_snapshots` — AI 분석 시점의 데이터 컨텍스트 스냅샷

AI 호출 시점에 **실제로 주입된 데이터 집합을 불변 스냅샷으로 보존**한다. 답변 재현·감사·리포트 근거에 사용되며, `data_hash`로 동일 컨텍스트 재사용(중복 저장 방지)을 지원한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 스냅샷 식별자 |
| `session_id` | BIGINT | FK → `ai_chat_sessions.id` | 관련 채팅 세션 (채팅 컨텍스트) |
| `report_id` | BIGINT | FK → `rpt_reports.id` | 관련 리포트 (리포트 컨텍스트) |
| `snapshot_type` | VARCHAR(20) | NOT NULL | `CHAT` / `REPORT` |
| `indicator_codes` | JSONB | NOT NULL | 사용된 지표 코드 목록 |
| `period` | VARCHAR(10) | | 조회 기간 (`1M`/`3M`/`6M`/`1Y`/`5Y`) |
| `source_codes` | JSONB | | 사용된 데이터 소스 코드 목록 |
| `data_summary` | JSONB | NOT NULL | 압축 데이터 요약 — `[{indicator, observed_at, value, change_pct}, ...]` |
| `data_hash` | VARCHAR(64) | NOT NULL | 컨텍스트 지문(SHA-256) — 동일 데이터셋 재사용/중복 방지 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 스냅샷 시각 |

**인덱스**
- PK: `ai_context_snapshots_pkey (id)`
- INDEX: `idx_ai_context_snapshots_session (session_id)`
- INDEX: `idx_ai_context_snapshots_report (report_id)`
- INDEX: `idx_ai_context_snapshots_hash (data_hash)`

**외래키 관계**
- `session_id` → `ai_chat_sessions.id`
- `report_id` → `rpt_reports.id`

---

### 2.4 Report Context

#### `rpt_reports` — 리포트 마스터

생성된 1페이지 AI 리포트의 마스터. 상태(`GENERATING` → `COMPLETED`/`FAILED`)로 비동기 생성 진행을 관리한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 리포트 식별자 |
| `user_id` | BIGINT | NOT NULL, FK → `usr_users.id` | 소유 사용자 |
| `title` | VARCHAR(200) | NOT NULL | 리포트 제목 |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'GENERATING' | `GENERATING` / `COMPLETED` / `FAILED` |
| `report_date` | DATE | NOT NULL | 리포트 기준일 |
| `period_start` | DATE | | 분석 시작일 |
| `period_end` | DATE | | 분석 종료일 |
| `model_name` | VARCHAR(64) | | 사용 모델 |
| `summary` | TEXT | | AI Conclusion 요약 (1페이지 상단 요약용) |
| `context_snapshot_id` | BIGINT | FK → `ai_context_snapshots.id` | 생성에 사용된 데이터 컨텍스트 스냅샷 |
| `error_message` | TEXT | | 생성 실패 원인 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `rpt_reports_pkey (id)`
- INDEX: `idx_rpt_reports_user_date (user_id, report_date DESC)` — 사용자별 리포트 이력 조회
- INDEX: `idx_rpt_reports_status (status)` — 미완료 생성 작업 조회

**외래키 관계**
- `user_id` → `usr_users.id`
- `context_snapshot_id` → `ai_context_snapshots.id`

---

#### `rpt_report_sections` — 리포트 섹션별 내용

1페이지 리포트의 고정 섹션(Market Overview, Liquidity, Inflation 등)별 내용을 마크다운으로 저장한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 섹션 식별자 |
| `report_id` | BIGINT | NOT NULL, FK → `rpt_reports.id` | 소속 리포트 |
| `section_code` | VARCHAR(40) | NOT NULL | `MARKET_OVERVIEW` / `KEY_CHANGES` / `LIQUIDITY` / `INFLATION` / `INTEREST_RATE` / `DOLLAR` / `COMMODITIES` / `RISK_FACTORS` / `AI_CONCLUSION` |
| `title` | VARCHAR(200) | NOT NULL | 섹션 제목 (국문/영문 표기 규칙) |
| `content_md` | TEXT | NOT NULL | 섹션 본문 (마크다운) |
| `sort_order` | INTEGER | NOT NULL | 섹션 표시 순서 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |

**인덱스**
- PK: `rpt_report_sections_pkey (id)`
- UNIQUE: `uk_rpt_report_sections (report_id, section_code)` — 리포트당 섹션 코드 1건
- INDEX: `idx_rpt_report_sections_report (report_id, sort_order)`

**외래키 관계**
- `report_id` → `rpt_reports.id`

---

### 2.5 User & Settings Context

#### `usr_users` — 사용자

개인 서비스의 사용자 계정. 개인용 운영이나 다중 사용자 확장 가능한 스키마로 설계한다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 사용자 식별자 |
| `email` | VARCHAR(320) | UNIQUE, NOT NULL | 로그인 이메일 |
| `password_hash` | VARCHAR(100) | NOT NULL | BCrypt 해시 |
| `nickname` | VARCHAR(100) | | 표시 이름 |
| `role` | VARCHAR(20) | NOT NULL, DEFAULT 'USER' | 권한 (`USER` / `ADMIN`) |
| `is_active` | BOOLEAN | NOT NULL, DEFAULT true | 활성 여부 |
| `last_login_at` | TIMESTAMPTZ | | 마지막 로그인 시각 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 가입 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `usr_users_pkey (id)`
- UNIQUE: `uk_usr_users_email (email)`

---

#### `usr_user_settings` — 사용자 설정

알림·기본 모델·기본 기간·타임존 등 사용자별 환경 설정.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 설정 식별자 |
| `user_id` | BIGINT | UNIQUE, NOT NULL, FK → `usr_users.id` | 소유 사용자 |
| `preferred_model` | VARCHAR(64) | | 선호 AI 모델 (NULL이면 시스템 기본) |
| `default_period` | VARCHAR(10) | NOT NULL, DEFAULT '1Y' | 기본 조회 기간 |
| `timezone` | VARCHAR(64) | NOT NULL, DEFAULT 'UTC' | 사용자 타임존 |
| `notification_enabled` | BOOLEAN | NOT NULL, DEFAULT true | 알림 활성 여부 |
| `notification_lead_days` | SMALLINT | NOT NULL, DEFAULT 1 | 이벤트 N일 전 알림 |
| `theme` | VARCHAR(20) | NOT NULL, DEFAULT 'LIGHT' | UI 테마 |
| `metadata` | JSONB | | 확장 설정 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `usr_user_settings_pkey (id)`
- UNIQUE: `uk_usr_user_settings_user (user_id)`

**외래키 관계**
- `user_id` → `usr_users.id`

---

#### `usr_watchlist` — 관심 지표

대시보드 상단 고정(핀)을 위한 사용자별 관심 지표.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 항목 식별자 |
| `user_id` | BIGINT | NOT NULL, FK → `usr_users.id` | 소유 사용자 |
| `indicator_code` | VARCHAR(64) | NOT NULL, FK → `mkt_indicators.code` | 고정할 지표 |
| `display_order` | INTEGER | NOT NULL, DEFAULT 0 | 표시 순서 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |

**인덱스**
- PK: `usr_watchlist_pkey (id)`
- UNIQUE: `uk_usr_watchlist (user_id, indicator_code)`
- INDEX: `idx_usr_watchlist_user (user_id, display_order)`

**외래키 관계**
- `user_id` → `usr_users.id`
- `indicator_code` → `mkt_indicators.code`

---

### 2.6 Calendar/Notification Context

#### `cal_economic_events` — 경제 이벤트 (캘린더)

경제 지표 발표일(CPI, PCE, FOMC, NFP 등)과 사용자가 등록한 실적 발표일(EARNINGS)을 통합 관리한다. `user_id`가 NULL이면 시스템 기본 경제 이벤트, 값이 있으면 사용자 등록 이벤트다.

| 컬럼 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | BIGINT | PK, Identity | 이벤트 식별자 |
| `user_id` | BIGINT | FK → `usr_users.id` | 소유 사용자 (NULL = 시스템/경제 이벤트) |
| `title` | VARCHAR(200) | NOT NULL | 이벤트 제목 |
| `event_type` | VARCHAR(30) | NOT NULL | `CPI` / `PCE` / `FOMC` / `NFP` / `EARNINGS` / `OTHER` |
| `importance` | VARCHAR(10) | NOT NULL, DEFAULT 'MEDIUM' | 중요도 `HIGH` / `MEDIUM` / `LOW` |
| `event_at` | TIMESTAMPTZ | NOT NULL | 발표/이벤트 일시 |
| `indicator_code` | VARCHAR(64) | FK → `mkt_indicators.code` | 연관 지표 (예: CPI → `CPI`) |
| `source` | VARCHAR(50) | | 이벤트 출처 (`FRED`/`BLS`/`BEA`/`MANUAL`/`USER`) |
| `description` | TEXT | | 상세 설명 |
| `is_user_event` | BOOLEAN | NOT NULL, DEFAULT false | 사용자 등록 여부 |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 생성 시각 |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | 수정 시각 |

**인덱스**
- PK: `cal_economic_events_pkey (id)`
- INDEX: `idx_cal_economic_events_time (event_at)` — 기간 필터(`from`, `to`) 조회
- INDEX: `idx_cal_economic_events_type (event_type, event_at)`
- INDEX: `idx_cal_economic_events_user (user_id)`

**외래키 관계**
- `user_id` → `usr_users.id`
- `indicator_code` → `mkt_indicators.code`

---

## 3. ERD (관계도)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                        User & Settings Context                             │
│                                                                            │
│  usr_users ──┬── usr_user_settings (1:1)                                    │
│      ▲       │                                                             │
│      │       └── usr_watchlist (1:N) ──▶ mkt_indicators                    │
│      │                                                                      │
│      │                 (user_id)                                            │
└──────┼──────────────────────────────────────────────────────────────────────┘
       │
┌──────┼──────────────────────────────────────────────────────────────────────┐
│      │                    AI Analysis Context                               │
│      │                                                                    │
│      │        ai_chat_sessions ──┬── ai_chat_messages ──▶ ai_context_snapshots
│      │              ▲            │        │                      │
│      │              └────────────┘        └──────────────────────┤
│      └───────────────────────────────────────────────────────────│
│                                                                    │
└────────────────────────────────────────────────────────────────────│─────────
                                                                     │
┌────────────────────────────────────────────────────────────────────┼─────────
│                    Report Context                                  │
│                                                                    │
│   rpt_reports ──┬── rpt_report_sections (1:N)                      │
│        │        │                                                  │
│        │        └──▶ ai_context_snapshots (context_snapshot_id) ◀──┘
│        │                                                          │
│        ▼                                                          │
│   rpt_reports.user_id ──▶ usr_users                               │
└──────────────────────────────────────────────────────────────────────────────
```

```
col_data_sources ──┬── col_raw_observations (1:N) ──▶ col_collection_jobs
                   │                                          ▲
                   │                                          │ schedule_id
                   ├── col_collection_jobs (1:N) ─────────────┘
                   └── col_collection_schedules (1:N) ────────┘
                   ▲
                   │ source_code
                   │
mkt_indicators ◀───┴── (source_code, 파생지표는 NULL)
       │
       ├── mkt_indicator_series (1:N, indicator_code)
       ├── mkt_indicator_latest (1:1, indicator_code)
       └── cal_economic_events (1:N, indicator_code)

usr_users ──▶ ai_chat_sessions ──▶ ai_chat_messages
usr_users ──▶ rpt_reports
usr_users ──▶ cal_economic_events (사용자 실적 이벤트)
```

**핵심 흐름 요약**

```
수집: col_data_sources → col_collection_schedules → col_collection_jobs → col_raw_observations(원본 보존)
정제: col_raw_observations → mkt_indicator_series(정규화) → mkt_indicator_latest(캐시)
AI:   mkt_indicator_series → ai_context_snapshots(스냅샷) → ai_chat_messages / rpt_reports
```

---

## 4. 인덱스 전략

### 4.1 시계열 조회 (가장 중요 — Core Context)

| 질의 패턴 | 인덱스 | 비고 |
|-----------|--------|------|
| 지표별 기간 조회(`?range=1M|3M|6M|1Y|5Y`) | `idx_mkt_indicator_series_range (indicator_code, observed_at DESC)` | 복합인덱스, 가장 자주 실행되는 질의 |
| 최신 1건 조회 | 동일 인덱스 + `LIMIT 1 DESC` | 정렬 역순 스캔 활용 |
| 최신값 캐시 조회 | `uk_mkt_indicator_latest (indicator_code)` | 대시보드 카드는 이 테이블만 조회 |

### 4.2 수집/운영 질의 (Data Collection)

| 질의 패턴 | 인덱스 |
|-----------|--------|
| 스케줄러 다음 실행 대상 | `idx_col_collection_schedules_next_run (next_run_at)` |
| 소스별 최근 수집 이력 | `idx_col_collection_jobs_source_time (source_code, started_at DESC)` |
| 미완료(실패/재시도) 작업 | `idx_col_collection_jobs_status (status)` |
| 시리즈별 원본 조회 | `idx_col_raw_observations_series (source_code, series_code, observed_at DESC)` |

### 4.3 사용자 이력 조회 (AI/Report)

| 질의 패턴 | 인덱스 |
|-----------|--------|
| 사용자별 최근 채팅 세션 | `idx_ai_chat_sessions_user (user_id, updated_at DESC)` |
| 세션 내 메시지 순서 | `idx_ai_chat_messages_session (session_id, created_at)` |
| 사용자별 리포트 이력 | `idx_rpt_reports_user_date (user_id, report_date DESC)` |
| 사용자별 캘린더 | `idx_cal_economic_events_user (user_id)` |

### 4.4 인덱스 원칙 요약

1. **유니크 제약 = 멱등성의 근거** — `(indicator_code, observed_at)`, `(source_code, series_code, fetched_at)` 등은 `INSERT ... ON CONFLICT DO UPDATE`로 Upsert한다.
2. **정렬(ORDER BY) 컬럼을 인덱스 마지막에 역순 포함** — 시계열·이력 조회의 최신순 정렬을 인덱스 스캔으로 해결.
3. **복합인덱스는 카디널리티 높은(선택도 낮은) 컬럼 우선** — `indicator_code` → `observed_at` 순서.
4. **Bitmap/부분인덱스 검토 지점** — `status` 등 저카디널리티 컬럼은 `WHERE status IN ('FAILED','RETRYING')` 같은 부분인덱스(`WHERE status <> 'SUCCESS'`)로 전환 검토.
5. **오버 인덱싱 방지** — 쓰기 부담과 저장 공간을 고려, MVP 단계에서는 상기 핵심 인덱스만 유지하고 실제 실행 계획(`EXPLAIN ANALYZE`)으로 추가 여부를 결정한다.

---

## 5. pgvector 활용 방안 (AI Knowledge 검색)

### 5.1 목적

ADR-001에 따라 초기에는 별도 Vector DB를 도입하지 않고 PostgreSQL **pgvector 확장**을 예비 적용한다. AI Knowledge(리포트·채팅 이력·경제 이벤트)의 임베딩 유사도 검색이 필요해지는 Phase 5(Advanced)에 대비한다.

### 5.2 예비 테이블 설계 (Phase 5 도입 시 추가)

```sql
-- 확장 활성화 (migration에서 1회 실행)
CREATE EXTENSION IF NOT EXISTS vector;

-- AI Knowledge 임베딩
CREATE TABLE ai_knowledge_chunks (
    id            BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    source_type   VARCHAR(20)     NOT NULL,          -- REPORT | CHAT | CONTEXT
    source_id     BIGINT          NOT NULL,          -- rpt_reports.id / ai_chat_messages.id / ai_context_snapshots.id
    content       TEXT            NOT NULL,          -- 청크 원문
    section_code  VARCHAR(40),                       -- 리포트 섹션 등 (선택)
    embedding     VECTOR(1536),                      -- 모델 임베딩 차원 (모델 확정 후 조정)
    model_name    VARCHAR(64)     NOT NULL,          -- 임베딩 모델 (차원 호환성 관리)
    created_at    TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_knowledge_chunks_embedding
    ON ai_knowledge_chunks USING hnsw (embedding vector_cosine_ops);
```

### 5.3 활용 시나리오

| 시나리오 | 검색 대상 | 목적 |
|----------|-----------|------|
| 유사 리포트 재사용 | 리포트 섹션 임베딩 | 과거 유사 환경의 분석·결론 참고 |
| 채팅 이력 검색 | 채팅 메시지 임베딩 | "이전에 유동성 질문에 뭐라고 답했지?" |
| 컨텍스트 기반 RAG | 컨텍스트 스냅샷 임베딩 | 유사 데이터셋 스냅샷 재사용(`data_hash`와 병행) |

### 5.4 운영 원칙

- **`data_hash` 우선, 임베딩은 보조** — 동일 데이터셋 판별은 결정적 `data_hash`(SHA-256)로 먼저 처리하고, 의미 검색이 필요한 경우만 임베딩을 사용한다.
- **임베딩 모델 변경 시 컬럼 추가 방식** — 임베딩 차원이 달라지면 기존 `embedding` 컬럼을 재활용하지 않고 `embedding_glm` 등 모델명 접미사 컬럼을 추가해 차원 혼용을 방지한다.
- **MVP(Phase 1~3)에는 해당 테이블을 생성하지 않는다.** 확장이 필요해질 때 별도 Flyway migration으로 추가한다.

---

## 6. 마이그레이션 전략

### 6.1 도구: Flyway

- 스키마 관리는 **Flyway**를 사용하며, Spring Boot 부팅 시 `src/main/resources/db/migration/` 하위 스크립트를 순서대로 실행한다.

### 6.2 명명 규칙

```
V{버전}__{설명}.sql
```

| 파일명 | 내용 |
|--------|------|
| `V1__init_schema.sql` | 초기 전체 스키마 생성 (모든 Context 테이블) |
| `V2__seed_indicators.sql` | 지표 마스터 시드 데이터 (FRED 시리즈 매핑 등) |
| `V3__add_xxx.sql` | 이후 변경 (컬럼 추가, 인덱스 추가 등) |

> - 버전은 **전역 단조 증가 정수**, 한 번 반영된 버전은 수정하지 않고 이후 버전으로 변경을 추가한다.
> - `V1__init_schema.sql`에는 각 Context의 테이블 접두사를 사용한 CREATE TABLE, UNIQUE/INDEX, FK를 모두 포함한다.
> - 초기 데이터(지표 마스터, 경제 이벤트, 소스 정의)는 **시드(Seed) 스크립트**로 분리한다.

### 6.3 스키마 vs 시드 분리

| 구분 | 파일 | 적용 시점 |
|------|------|-----------|
| 스키마 (DDL) | `V1__init_schema.sql` | 매 배포 |
| 참조·마스터 시드 (DML) | `V2__seed_indicators.sql` 등 | 매 배포 (멱등 `INSERT ... ON CONFLICT`) |
| 운영 데이터 (수집 데이터) | 해당 없음 — 애플리케이션 수집 | 스케줄러가 저장 |

### 6.4 작업 흐름 (Agent 협업 시)

1. 각 Agent는 **브랜치별로 마이그레이션 스크립트를 추가**한다.
2. 병합 전 리뷰에서 **이전 마이그레이션 수정 금지** 원칙을 준수한다.
3. 병합 순서 충돌(버전 중복)은 병합 시 오름차순으로 재정렬하여 해결한다.
4. 로컬/CI에서 `flyway.validate()`로 체크섬 불일치를 사전 감지한다.

### 6.5 검증 및 롤백

- **검증:** `mvn flyway:info`/`validate`로 적용 상태 확인, `spring.flyway.validate-on-migrate: true` 유지.
- **롤백:** Flyway의 자동 롤백은 지원하지 않으므로, 문제 발생 시 **보상(Compensating) 마이그레이션**을 다음 버전으로 작성한다. (예: `V4__revert_add_xxx.sql`)
- **프로덕션 데이터 보호:** 파괴적 변경(컬럼 삭제)은 두 단계로 나눠 수행 — (1) 비활성화/백업, (2) 다음 배포에서 삭제.

### 6.6 DB 접근 계층과의 관계

- JPA 엔티티는 Flyway 스키마와 **항상 정합**을 유지한다 (`ddl-auto: none`, Flyway가 스키마 소유).
- 인덱스·유니크 제약은 스키마 마이그레이션에 정의하고, JPA 애노테이션은 조회 성능 외 설명 목적으로만 사용한다.

---

*본 문서는 ARCHITECTURE.md §3의 Bounded Context별 테이블 격리 규칙과 ADR-001(PostgreSQL + pgvector 예비) 결정을 기반으로 작성되었으며, 스키마 변경은 Flyway 마이그레이션으로 반영하고 이 문서를 갱신한다.*
