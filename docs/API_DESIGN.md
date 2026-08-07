# REST API 설계서 (API Design)

> **기반 문서:** [PROJECT_SPEC.md](./PROJECT_SPEC.md), [PRD.md](./PRD.md), [ARCHITECTURE.md](./ARCHITECTURE.md), [DB_SCHEMA.md](./DB_SCHEMA.md)
> **버전:** 1.0
> **상태:** Draft
> **작성일:** 2026-08-07

---

## 1. API 설계 원칙

### 1.1 RESTful 원칙

- **리소스 중심 설계:** URL은 동작(Verb)이 아닌 명사(리소스)로 표현한다. (`/api/v1/indicators`, `/api/v1/reports`)
- **HTTP Method로 동작 표현:** 조회(`GET`), 생성(`POST`), 수정(`PUT`/`PATCH`), 삭제(`DELETE`)
- **상태 코드 활용:** 성공/실패는 HTTP 상태 코드로 표현하며, 세부 원인은 응답 본문의 `error.code`로 표현한다.
- **무상태(Stateless):** 서버는 세션 상태를 유지하지 않고, 요청마다 JWT로 인증 정보를 전달받는다.
- **컬렉션/항목 리소스:** 컬렉션(`/api/v1/reports`)과 단일 항목(`/api/v1/reports/{id}`)을 분리한다.

### 1.2 리소스 명명 규칙

| 규칙 | 예시 |
|------|------|
| 리소스는 **kebab-case** 복수형 명사 | `/api/v1/indicators`, `/api/v1/chat/sessions` |
| 하위 리소스는 부모 리소스 아래 중첩 | `/api/v1/chat/sessions/{id}/messages` |
| 경로 파라미터는 소문자 | `/api/v1/indicators/{code}` |
| 쿼리 파라미터는 **camelCase** | `?range=1Y`, `?eventType=CPI` |
| JSON 필드는 **camelCase** | `indicatorCode`, `observedAt`, `changePct` |
| 시간 필드는 **ISO 8601 (UTC, RFC 3339)** | `2026-08-07T09:00:00Z` |

### 1.3 버저닝 전략

- **URI 경로 버저닝**을 채택한다. (`/api/v1/...`)
- **비하위 호환 변경** 발생 시 v1을 유지하면서 `/api/v2`로 추가한다. 마이그레이션 기간 동안 두 버전을 병행 제공한다.
- 마이너/패치 변경(필드 추가 등)은 버전을 올리지 않으며, 응답에 필드 추가는 비하위 호환으로 간주하지 않는다.
- `Accept: application/json;version=1` 같은 헤더 기반 버저닝은 도입하지 않는다(단순성 우선).

### 1.4 일반 규칙

- 모든 엔드포인트는 `/api/v1` 접두사를 사용한다.
- SSE(Server-Sent Events) 스트리밍을 제외한 모든 응답은 표준 래퍼(§2.2)를 사용한다.
- 인증이 필요한 엔드포인트는 본 문서에서 `Auth: JWT`로 표기한다.
- 관리자 전용 엔드포인트는 `Auth: JWT (ADMIN)`로 표기한다.

---

## 2. 공통 규격

### 2.1 요청/응답 포맷

- 요청·응답 모두 **JSON (UTF-8)** 기반이며, `Content-Type: application/json`을 사용한다.
- 응답 헤더 `Cache-Control`은 조회성 시계열 API에 캐싱 정책을 명시한다. (§4 참고)
- 시간값은 항상 ISO 8601 UTC 문자열(`2026-08-07T09:00:00Z`)로 표현한다.
- 숫자는 IEEE-754 배정밀도 범위 내 일반 JSON 숫자로 표현하되, 금액·비율은 서버에서 `numeric`으로 계산 후 응답 시 문자열이 아닌 숫자로 직렬화한다.

### 2.2 표준 응답 래퍼

모든 비-스트리밍 응답은 다음 래퍼 구조를 사용한다.

```json
{
  "success": true,
  "data": { },
  "error": null,
  "meta": { }
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| `success` | boolean | 요청 성공 여부 (`true` / `false`) |
| `data` | object \| array \| null | 요청 결과 페이로드. 에러 시 `null` |
| `error` | object \| null | 에러 상세. 성공 시 `null` |
| `meta` | object | 페이지네이션 등 부가 정보. 필요 없는 경우 빈 객체 |

### 2.3 에러 응답 규격

에러 응답은 HTTP 4xx/5xx 상태 코드와 함께 다음 구조를 반환한다.

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "RESOURCE_NOT_FOUND",
    "message": "리소스를 찾을 수 없습니다.",
    "details": [
      { "field": "indicatorCode", "reason": "SPREAD_10Y_2Z 는 존재하지 않는 지표 코드입니다." }
    ]
  },
  "meta": {}
}
```

### 2.4 에러 코드 체계

에러 코드는 `{대분류}_{세부}` 문자열 코드를 사용하며, 대분류는 HTTP 상태 코드와 대응한다. 클라이언트는 HTTP 상태 코드가 아닌 `error.code`로 분기 처리하는 것을 권장한다.

| HTTP Status | Error Code | 의미 |
|------------|-----------|------|
| 400 | `INVALID_REQUEST` | 요청 본문이 잘못됨 (JSON 파싱 실패, 비어있는 본문 등) |
| 400 | `INVALID_PARAMETER` | 요청 파라미터 검증 실패 (필수 누락, 형식 오류) |
| 401 | `UNAUTHORIZED` | 인증 정보 없음 (토큰 미포함, 형식 오류) |
| 401 | `TOKEN_EXPIRED` | 토큰 만료 (Refresh Token 재발급 필요) |
| 403 | `FORBIDDEN` | 권한 없음 (ADMIN 전용 리소스 등) |
| 404 | `RESOURCE_NOT_FOUND` | 리소스 존재하지 않음 |
| 409 | `DUPLICATE_RESOURCE` | 중복 생성 시도 (이메일 중복, 관심 지표 중복 등) |
| 413 | `PAYLOAD_TOO_LARGE` | 요청 본문 크기 초과 |
| 422 | `UNPROCESSABLE_ENTITY` | 비즈니스 규칙 위반 (비밀번호 정책, 지원하지 않는 모델 등) |
| 429 | `RATE_LIMITED` | 요청 한도 초과 (§4 참고) |
| 500 | `INTERNAL_SERVER_ERROR` | 서버 내부 오류 (클라이언트 재시도 가능) |
| 502 | `UPSTREAM_ERROR` | 외부 데이터 소스(FRED, Treasury 등) 오류 |
| 503 | `AI_PROVIDER_UNAVAILABLE` | LLM Provider 일시 장애 또는 한도 초과 |
| 503 | `COLLECTION_IN_PROGRESS` | 수집 작업 진행 중 (동일 시리즈 중복 트리거 시) |

**에러 코드 부가 규칙**
- `details`는 필드 단위 검증 오류를 배열로 나열한다. 배열이 비어 있으면 `[]`.
- 서버 내부 예외 메시지는 노출하지 않으며, `message`는 클라이언트 표시용 일반 메시지로 제한한다. 상세 스택은 서버 로그로만 기록한다.

### 2.5 페이지네이션 규격

목록 조회는 **offset 기반(페이지 번호)** 페이지네이션을 사용한다.

**요청 파라미터**

| 파라미터 | 타입 | 기본값 | 최대 | 설명 |
|---------|------|--------|------|------|
| `page` | integer | 1 | - | 1부터 시작하는 페이지 번호 |
| `size` | integer | 20 | 100 | 페이지당 항목 수 |

**응답 `meta`**

```json
{
  "page": 1,
  "size": 20,
  "totalCount": 158,
  "totalPages": 8,
  "hasNext": true
}
```

> 시계열(`series`) 등 시간 순서 기반 데이터는 페이지네이션 대신 `from`/`to` 또는 `range` 필터를 사용한다.

### 2.6 인증 방식 (JWT Bearer Token)

- **Bearer Token 방식**을 사용한다. 모든 보호 리소스 요청은 `Authorization` 헤더에 Access Token을 포함한다.

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

- **토큰 구성**
  - **Access Token:** JWT, 수명 30분. 서명 방식 `HS256`, 클레임에 `sub`(userId), `role`, `exp`, `iat`, `jti` 포함.
  - **Refresh Token:** 불투명 문자열, 수명 14일, DB(`usr_users` 연관)에 보관. Access Token 만료 시 재발급에 사용.
- **미인증 응답:** `401 UNAUTHORIZED` (토큰 누락), `401 TOKEN_EXPIRED` (만료). Refresh Token으로 재발급을 받고 재요청한다.
- **관리자 리소스:** `403 FORBIDDEN` — `role != ADMIN`일 때 거부.
- 인증이 필요한 엔드포인트는 각 섹션에서 `Auth: JWT`로 표기한다.

---

## 3. 엔드포인트 정의

---

### 3.1 Dashboard API (Market Data Context)

**지표 그룹 코드:** `RATE_MONEY`(금리/통화), `FX_COMMODITY`(환율/원자재), `MACRO`(거시경제)
**지표 단위 코드:** `PERCENT`(%), `PCT_CHG`(변화율), `INDEX`(지수), `USD`, `NONE`
**기간 코드:** `1M` / `3M` / `6M` / `1Y` / `5Y`

#### GET `/api/v1/indicators` — 지표 목록

대시보드에 노출되는 지표 마스터와 최신값(캐시)을 목록으로 조회한다. (Auth: JWT)

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `group` | string | N | - | 지표 그룹 필터 (`RATE_MONEY` / `FX_COMMODITY` / `MACRO`) |
| `keyword` | string | N | - | 코드·이름 부분 검색 |
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 20 | 페이지당 항목 수 (max 100) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "code": "SPREAD_10Y_2Y",
        "name": "미국 10Y-2Y 금리차",
        "groupCode": "RATE_MONEY",
        "unit": "PERCENT",
        "sourceCode": "FRED",
        "isDerived": true,
        "description": "미국 10년물과 2년물 국채금리 차이",
        "displayOrder": 1,
        "latest": {
          "value": 0.19,
          "observedAt": "2026-08-06T00:00:00Z",
          "prevValue": 0.15,
          "change": 0.04,
          "changePct": 26.67,
          "change1m": -18.2,
          "change3m": 34.5,
          "change6m": 22.1,
          "change1y": -55.3,
          "change5y": null
        }
      },
      {
        "code": "DXY",
        "name": "Dollar Index",
        "groupCode": "FX_COMMODITY",
        "unit": "INDEX",
        "sourceCode": "MARKET",
        "isDerived": false,
        "description": "미국 달러화 가치 지수",
        "displayOrder": 2,
        "latest": {
          "value": 104.09,
          "observedAt": "2026-08-07T08:00:00Z",
          "prevValue": 104.21,
          "change": -0.12,
          "changePct": -0.12,
          "change1m": 1.3,
          "change3m": -0.8,
          "change6m": -2.1,
          "change1y": 3.4,
          "change5y": null
        }
      }
    ]
  },
  "meta": { "page": 1, "size": 20, "totalCount": 42, "totalPages": 3, "hasNext": true }
}
```

---

#### GET `/api/v1/indicators/{code}` — 지표 상세

단일 지표의 메타데이터와 최신값·이전값·변화율(기간별)을 조회한다. (Auth: JWT)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `code` | string | Y | 지표 코드 (예: `SPREAD_10Y_2Y`, `DXY`, `WTI`, `CPI`) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "code": "WTI",
    "name": "WTI 유가",
    "groupCode": "FX_COMMODITY",
    "unit": "USD",
    "sourceCode": "MARKET",
    "seriesRef": "WTI",
    "isDerived": false,
    "description": "미국 서부텍사스중질유 현물 가격",
    "latest": {
      "value": 78.42,
      "observedAt": "2026-08-07T08:00:00Z",
      "prevValue": 77.95,
      "change": 0.47,
      "changePct": 0.60,
      "change1m": 4.2,
      "change3m": 7.1,
      "change6m": -3.4,
      "change1y": -6.8,
      "change5y": null
    }
  },
  "meta": {}
}
```

**에러 예시** (`404 RESOURCE_NOT_FOUND`)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "RESOURCE_NOT_FOUND",
    "message": "지표를 찾을 수 없습니다.",
    "details": [ { "field": "code", "reason": "SPREAD_10Y_2Z 는 존재하지 않는 지표 코드입니다." } ]
  },
  "meta": {}
}
```

---

#### GET `/api/v1/indicators/{code}/series` — 시계열 데이터

지표의 정규화된 시계열 데이터를 기간 필터로 조회한다. 차트 및 AI Context 구성에 사용된다. (Auth: JWT)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `code` | string | Y | 지표 코드 |

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `range` | string | N | `1Y` | 기간 필터 — `1M` / `3M` / `6M` / `1Y` / `5Y` |
| `from` | string | N | - | 사용자 지정 시작일 (ISO 8601). `range`보다 우선 |
| `to` | string | N | - | 사용자 지정 종료일 (ISO 8601) |
| `interval` | string | N | `daily` | 집계 간격 — `daily` / `weekly` / `monthly` |

> `range`와 `from`/`to`를 동시에 지정하면 `from`/`to`를 우선한다. 두 값 모두 없으면 기본 `1Y`이다.

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "code": "DXY",
    "name": "Dollar Index",
    "unit": "INDEX",
    "range": "1M",
    "points": [
      { "observedAt": "2026-07-08T00:00:00Z", "value": 104.35, "prevValue": 104.11, "change": 0.24, "changePct": 0.23 },
      { "observedAt": "2026-07-09T00:00:00Z", "value": 104.21, "prevValue": 104.35, "change": -0.14, "changePct": -0.13 },
      { "observedAt": "2026-08-06T00:00:00Z", "value": 104.09, "prevValue": 104.21, "change": -0.12, "changePct": -0.12 }
    ]
  },
  "meta": {}
}
```

---

#### GET `/api/v1/indicators/latest` — 전체 최신 지표 요약

활성화된 전체 지표의 최신값·이전값·변화율을 그룹 순서대로 일괄 조회한다. `mkt_indicator_latest` 캐시 테이블을 조회한다. (Auth: JWT)

> 경로 리터럴(`latest`)이 경로 변수(`{code}`)보다 우선 매칭되므로, `/api/v1/indicators/latest`는 상세 조회로 해석되지 않는다.

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "generatedAt": "2026-08-07T09:00:00Z",
    "items": [
      {
        "code": "SPREAD_10Y_2Y",
        "name": "미국 10Y-2Y 금리차",
        "groupCode": "RATE_MONEY",
        "unit": "PERCENT",
        "latestValue": 0.19,
        "latestObservedAt": "2026-08-06T00:00:00Z",
        "prevValue": 0.15,
        "change": 0.04,
        "changePct": 26.67,
        "change1m": -18.2,
        "change3m": 34.5,
        "change6m": 22.1,
        "change1y": -55.3,
        "change5y": null
      },
      {
        "code": "DXY",
        "name": "Dollar Index",
        "groupCode": "FX_COMMODITY",
        "unit": "INDEX",
        "latestValue": 104.09,
        "latestObservedAt": "2026-08-07T08:00:00Z",
        "prevValue": 104.21,
        "change": -0.12,
        "changePct": -0.12,
        "change1m": 1.3,
        "change3m": -0.8,
        "change6m": -2.1,
        "change1y": 3.4,
        "change5y": null
      }
    ]
  },
  "meta": {}
}
```

---

#### GET `/api/v1/dashboard/overview` — 대시보드 통합 뷰

대시보드 첫 화면 렌더링을 위한 **그룹별 지표 + 최신값 + 변화율** 통합 응답. (Auth: JWT)

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "generatedAt": "2026-08-07T09:00:00Z",
    "groups": [
      {
        "groupCode": "RATE_MONEY",
        "groupName": "금리/통화",
        "indicators": [
          {
            "code": "SPREAD_10Y_2Y",
            "name": "미국 10Y-2Y 금리차",
            "unit": "PERCENT",
            "latestValue": 0.19,
            "latestObservedAt": "2026-08-06T00:00:00Z",
            "prevValue": 0.15,
            "change": 0.04,
            "changePct": 26.67
          }
        ]
      },
      {
        "groupCode": "FX_COMMODITY",
        "groupName": "환율/원자재",
        "indicators": [
          {
            "code": "DXY",
            "name": "Dollar Index",
            "unit": "INDEX",
            "latestValue": 104.09,
            "latestObservedAt": "2026-08-07T08:00:00Z",
            "prevValue": 104.21,
            "change": -0.12,
            "changePct": -0.12
          }
        ]
      },
      {
        "groupCode": "MACRO",
        "groupName": "거시경제 지표",
        "indicators": [
          {
            "code": "CPI",
            "name": "미국 소비자물가지수 (전년동월비)",
            "unit": "PCT_CHG",
            "latestValue": 3.1,
            "latestObservedAt": "2026-07-01T00:00:00Z",
            "prevValue": 3.3,
            "change": -0.2,
            "changePct": -6.06
          }
        ]
      }
    ]
  },
  "meta": {}
}
```

---

### 3.2 AI Chat API (AI Analysis Context)

> AI 답변은 반드시 **플랫폼에 저장된 실데이터 Context**를 기반으로 생성된다(PRD FR-6). 답변에는 사용된 지표·기간·소스(근거)가 함께 반환된다.

#### POST `/api/v1/chat/sessions` — 새 채팅 세션 생성

새 대화 세션을 생성한다. (Auth: JWT)

**요청 본문**

```json
{
  "title": "미국 유동성 환경 분석",
  "modelName": "glm-5.2"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `title` | string | N | 세션 제목 (미지정 시 첫 질문 기반 자동 생성) |
| `modelName` | string | N | 사용할 모델 (`glm-5.2`, `glm-5-turbo`, `mimo-v2.5-pro`). 미지정 시 사용자 설정 기본 모델 |

**응답 예시** (`201 Created`)

```json
{
  "success": true,
  "data": {
    "id": 1024,
    "title": "미국 유동성 환경 분석",
    "status": "ACTIVE",
    "modelName": "glm-5.2",
    "lastMessageAt": null,
    "createdAt": "2026-08-07T09:00:00Z",
    "updatedAt": "2026-08-07T09:00:00Z"
  },
  "meta": {}
}
```

**에러 예시** (`422 UNPROCESSABLE_ENTITY` — 지원하지 않는 모델)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "UNPROCESSABLE_ENTITY",
    "message": "지원하지 않는 모델입니다.",
    "details": [ { "field": "modelName", "reason": "model-xyz 는 사용 가능한 모델 목록에 없습니다." } ]
  },
  "meta": {}
}
```

---

#### GET `/api/v1/chat/sessions` — 세션 목록

현재 사용자의 채팅 세션 목록을 최신순으로 조회한다. (Auth: JWT)

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 20 | 페이지당 항목 수 (max 100) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 1024,
        "title": "미국 유동성 환경 분석",
        "status": "ACTIVE",
        "modelName": "glm-5.2",
        "lastMessageAt": "2026-08-07T09:05:00Z",
        "messageCount": 4,
        "createdAt": "2026-08-07T09:00:00Z",
        "updatedAt": "2026-08-07T09:05:00Z"
      }
    ]
  },
  "meta": { "page": 1, "size": 20, "totalCount": 12, "totalPages": 1, "hasNext": false }
}
```

---

#### POST `/api/v1/chat/sessions/{id}/messages` — 메시지 전송

사용자 질문을 전송하고 AI 답변을 수신한다. 기본은 **SSE 스트리밍**이며, 근거(`evidence`)와 완료 이벤트로 종료된다. (Auth: JWT)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `id` | long | Y | 채팅 세션 ID |

**요청 본문**

```json
{
  "content": "현재 미국 유동성 환경은 위험자산에 우호적인가?"
}
```

**응답 — SSE 스트리밍** (`200 OK`, `Content-Type: text/event-stream`)

```
event: message
data: {"messageId": 9021, "delta": "현재 미국 유동성 환경은 M2 증가율 둔화와 Fed Reserve Balances 감소로 "}

event: message
data: {"messageId": 9021, "delta": "전반적으로 중립~완화적 수준입니다."}

event: evidence
data: {"contextSnapshotId": 55, "period": "1Y", "indicators": ["M2", "FED_RRP", "RESERVE_BALANCES"], "sources": ["FRED"]}

event: done
data: {"messageId": 9021, "tokensIn": 1250, "tokensOut": 320, "createdAt": "2026-08-07T09:05:00Z"}
```

| SSE 이벤트 | 설명 |
|-----------|------|
| `message` | 답변 내용의 조각(`delta`)을 스트리밍 |
| `evidence` | 답변에 사용된 데이터 근거 — 컨텍스트 스냅샷 ID, 지표, 기간, 소스 |
| `done` | 스트리밍 완료 — 최종 메시지 ID·토큰 수·생성 시각 |

> 스트리밍 중 오류 발생 시 `event: error` 로 `{"code": "AI_PROVIDER_UNAVAILABLE", "message": "..."}` 을 전송하고 종료한다.

---

#### GET `/api/v1/chat/sessions/{id}/messages` — 메시지 이력

세션의 질문/답변 메시지 이력을 시간순으로 조회한다. 답변에는 근거(`evidence`)가 포함된다. (Auth: JWT, 소유자 본인)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `id` | long | Y | 채팅 세션 ID |

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 50 | 페이지당 항목 수 (max 100) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 9020,
        "role": "USER",
        "content": "현재 미국 유동성 환경은 위험자산에 우호적인가?",
        "evidence": null,
        "tokensIn": null,
        "tokensOut": null,
        "feedback": 0,
        "createdAt": "2026-08-07T09:04:50Z"
      },
      {
        "id": 9021,
        "role": "ASSISTANT",
        "content": "현재 미국 유동성 환경은 M2 증가율 둔화와 Fed Reserve Balances 감소로 전반적으로 중립~완화적 수준입니다.",
        "evidence": {
          "contextSnapshotId": 55,
          "period": "1Y",
          "indicators": [
            { "code": "M2", "name": "미국 M2 통화량", "observedAt": "2026-07-01T00:00:00Z", "value": 21350.0, "changePct": 3.2 },
            { "code": "FED_RRP", "name": "Fed RRP 잔고", "observedAt": "2026-08-06T00:00:00Z", "value": 320.0, "changePct": -12.4 },
            { "code": "RESERVE_BALANCES", "name": "Fed Reserve Balances", "observedAt": "2026-08-05T00:00:00Z", "value": 3320.0, "changePct": 1.1 }
          ],
          "sources": ["FRED"]
        },
        "tokensIn": 1250,
        "tokensOut": 320,
        "feedback": 1,
        "createdAt": "2026-08-07T09:05:00Z"
      }
    ]
  },
  "meta": { "page": 1, "size": 50, "totalCount": 4, "totalPages": 1, "hasNext": false }
}
```

---

### 3.3 Report API (Report Context)

> 1페이지 리포트는 고정 섹션(Market Overview, Key Changes, Liquidity, Inflation, Interest Rate, Dollar, Commodities, Risk Factors, AI Conclusion)으로 구성된다(PRD FR-7).

#### POST `/api/v1/reports` — 리포트 생성 요청

리포트 생성을 요청한다. 생성은 비동기로 수행되며 즉시 `202 Accepted`와 함께 `GENERATING` 상태 리포트를 반환한다. (Auth: JWT)

**요청 본문**

```json
{
  "title": "2026-08-07 거시경제 리포트",
  "reportDate": "2026-08-07",
  "period": "1Y",
  "modelName": "glm-5.2"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `title` | string | N | 리포트 제목 (미지정 시 `{reportDate} 거시경제 리포트` 자동 생성) |
| `reportDate` | string | Y | 리포트 기준일 (`YYYY-MM-DD`) |
| `period` | string | N | 분석 기간 (`1M`/`3M`/`6M`/`1Y`/`5Y`, 기본 `1Y`) |
| `modelName` | string | N | 사용 모델 (미지정 시 사용자 설정 기본 모델) |

**응답 예시** (`202 Accepted`)

```json
{
  "success": true,
  "data": {
    "id": 77,
    "title": "2026-08-07 거시경제 리포트",
    "status": "GENERATING",
    "reportDate": "2026-08-07",
    "periodStart": "2025-08-07",
    "periodEnd": "2026-08-07",
    "modelName": "glm-5.2",
    "createdAt": "2026-08-07T09:10:00Z",
    "updatedAt": "2026-08-07T09:10:00Z"
  },
  "meta": {}
}
```

---

#### GET `/api/v1/reports` — 리포트 목록

현재 사용자의 리포트 이력을 최신순으로 조회한다. (Auth: JWT)

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 20 | 페이지당 항목 수 (max 100) |
| `status` | string | N | - | 상태 필터 (`GENERATING` / `COMPLETED` / `FAILED`) |
| `from` | string | N | - | 생성 시작일 필터 (`YYYY-MM-DD`) |
| `to` | string | N | - | 생성 종료일 필터 (`YYYY-MM-DD`) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 77,
        "title": "2026-08-07 거시경제 리포트",
        "status": "COMPLETED",
        "reportDate": "2026-08-07",
        "periodStart": "2025-08-07",
        "periodEnd": "2026-08-07",
        "modelName": "glm-5.2",
        "summary": "유동성은 중립~완화적, 인플레이션 둔화 추세. 금리 인하 기대 유지.",
        "createdAt": "2026-08-07T09:10:00Z",
        "updatedAt": "2026-08-07T09:12:00Z"
      }
    ]
  },
  "meta": { "page": 1, "size": 20, "totalCount": 3, "totalPages": 1, "hasNext": false }
}
```

---

#### GET `/api/v1/reports/{id}` — 리포트 상세

리포트 본문(섹션별 마크다운)과 생성에 사용된 데이터 근거를 조회한다. (Auth: JWT, 소유자 본인)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `id` | long | Y | 리포트 ID |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "id": 77,
    "title": "2026-08-07 거시경제 리포트",
    "status": "COMPLETED",
    "reportDate": "2026-08-07",
    "periodStart": "2025-08-07",
    "periodEnd": "2026-08-07",
    "modelName": "glm-5.2",
    "summary": "유동성은 중립~완화적, 인플레이션 둔화 추세. 금리 인하 기대 유지.",
    "sections": [
      {
        "sectionCode": "MARKET_OVERVIEW",
        "title": "Market Overview",
        "contentMd": "8월 첫째 주 주요 지표는 ...",
        "sortOrder": 1
      },
      {
        "sectionCode": "KEY_CHANGES",
        "title": "주요 변화",
        "contentMd": "- 10Y-2Y 스프레드가 +26bp 반등 ...",
        "sortOrder": 2
      },
      {
        "sectionCode": "LIQUIDITY",
        "title": "Liquidity",
        "contentMd": "M2 증가율 3.2% ...",
        "sortOrder": 3
      },
      {
        "sectionCode": "INFLATION",
        "title": "Inflation",
        "contentMd": "CPI 전년동월비 3.1% (직전 3.3%) ...",
        "sortOrder": 4
      },
      {
        "sectionCode": "INTEREST_RATE",
        "title": "Interest Rate",
        "contentMd": "...",
        "sortOrder": 5
      },
      {
        "sectionCode": "DOLLAR",
        "title": "Dollar",
        "contentMd": "...",
        "sortOrder": 6
      },
      {
        "sectionCode": "COMMODITIES",
        "title": "Commodities",
        "contentMd": "...",
        "sortOrder": 7
      },
      {
        "sectionCode": "RISK_FACTORS",
        "title": "Risk Factors",
        "contentMd": "...",
        "sortOrder": 8
      },
      {
        "sectionCode": "AI_CONCLUSION",
        "title": "AI Conclusion",
        "contentMd": "...",
        "sortOrder": 9
      }
    ],
    "sources": {
      "contextSnapshotId": 99,
      "period": "1Y",
      "indicators": [
        { "code": "SPREAD_10Y_2Y", "name": "미국 10Y-2Y 금리차", "observedAt": "2026-08-06T00:00:00Z", "value": 0.19, "changePct": 26.67 }
      ],
      "sources": ["FRED"]
    },
    "createdAt": "2026-08-07T09:10:00Z",
    "updatedAt": "2026-08-07T09:12:00Z"
  },
  "meta": {}
}
```

**에러 예시** (`404 RESOURCE_NOT_FOUND` — 타인 소유 리포트 조회 시에도 동일 응답, 리소스 존재 여부 노출 방지)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "RESOURCE_NOT_FOUND",
    "message": "리포트를 찾을 수 없습니다.",
    "details": []
  },
  "meta": {}
}
```

---

#### DELETE `/api/v1/reports/{id}` — 리포트 삭제

리포트와 섹션·근거 데이터를 함께 삭제한다. (Auth: JWT, 소유자 본인)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `id` | long | Y | 리포트 ID |

**응답 예시** (`204 No Content`)

```
HTTP/1.1 204 No Content
```

---

### 3.4 Calendar API (Calendar Context)

**이벤트 유형 코드:** `CPI` / `PCE` / `FOMC` / `NFP` / `EARNINGS` / `OTHER`
**중요도 코드:** `HIGH` / `MEDIUM` / `LOW`

#### GET `/api/v1/calendar/events` — 경제 이벤트 목록

경제 지표 발표일(CPI, PCE, FOMC, NFP 등)과 사용자 등록 실적 발표일을 기간으로 조회한다. 시스템 이벤트와 사용자 이벤트가 함께 반환된다. (Auth: JWT)

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `from` | string | Y | - | 조회 시작일 (`YYYY-MM-DD`) |
| `to` | string | Y | - | 조회 종료일 (`YYYY-MM-DD`) |
| `eventType` | string | N | - | 이벤트 유형 필터 (`CPI`/`PCE`/`FOMC`/`NFP`/`EARNINGS`/`OTHER`) |
| `importance` | string | N | - | 중요도 필터 (`HIGH`/`MEDIUM`/`LOW`) |
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 50 | 페이지당 항목 수 (max 100) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 3001,
        "eventType": "CPI",
        "title": "미국 7월 CPI 발표",
        "importance": "HIGH",
        "eventAt": "2026-08-12T12:30:00Z",
        "indicatorCode": "CPI",
        "source": "BLS",
        "description": "소비자물가지수 전월비·전년동월비",
        "isUserEvent": false
      },
      {
        "id": 3002,
        "eventType": "EARNINGS",
        "title": "AAPL 실적 발표",
        "importance": "MEDIUM",
        "eventAt": "2026-08-13T20:00:00Z",
        "indicatorCode": null,
        "source": "USER",
        "description": "사용자 등록 종목 실적 발표일",
        "isUserEvent": true
      }
    ]
  },
  "meta": { "page": 1, "size": 50, "totalCount": 23, "totalPages": 1, "hasNext": false }
}
```

---

#### GET `/api/v1/calendar/events/{id}` — 이벤트 상세

단일 캘린더 이벤트의 상세 정보를 조회한다. (Auth: JWT — 사용자 등록 이벤트는 소유자 본인만 조회 가능)

**Path 파라미터**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `id` | long | Y | 이벤트 ID |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "id": 3001,
    "eventType": "CPI",
    "title": "미국 7월 CPI 발표",
    "importance": "HIGH",
    "eventAt": "2026-08-12T12:30:00Z",
    "indicatorCode": "CPI",
    "source": "BLS",
    "description": "소비자물가지수 전월비·전년동월비",
    "isUserEvent": false,
    "createdAt": "2026-07-01T00:00:00Z",
    "updatedAt": "2026-07-01T00:00:00Z"
  },
  "meta": {}
}
```

> 사용자 이벤트 등록·수정·삭제(`POST`/`PUT`/`DELETE /api/v1/calendar/events`)는 Phase 3(PRD FR-5)에 별도로 추가 확장한다. 본 문서는 조회 엔드포인트를 기준으로 한다.

---

### 3.5 User & Settings API (User Context)

#### POST `/api/v1/auth/register` — 회원가입

사용자 계정을 생성하고 인증 토큰을 발급한다. (인증 불필요)

**요청 본문**

```json
{
  "email": "user@example.com",
  "password": "StrongPassword!123",
  "nickname": "kim"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `email` | string | Y | 로그인 이메일 (이메일 형식, 최대 320자) |
| `password` | string | Y | 비밀번호 (영문·숫자·특수문자 포함 8~64자) |
| `nickname` | string | N | 표시 이름 (최대 100자) |

**응답 예시** (`201 Created`)

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 1800,
    "user": {
      "id": 1,
      "email": "user@example.com",
      "nickname": "kim",
      "role": "USER",
      "createdAt": "2026-08-07T09:00:00Z"
    }
  },
  "meta": {}
}
```

**에러 예시** (`409 DUPLICATE_RESOURCE` — 이메일 중복)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "DUPLICATE_RESOURCE",
    "message": "이미 사용 중인 이메일입니다.",
    "details": [ { "field": "email", "reason": "user@example.com 은 이미 가입된 이메일입니다." } ]
  },
  "meta": {}
}
```

---

#### POST `/api/v1/auth/login` — 로그인

이메일·비밀번호로 인증하고 Access Token을 발급한다. (인증 불필요)

**요청 본문**

```json
{
  "email": "user@example.com",
  "password": "StrongPassword!123"
}
```

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "a3f8b1c9...",
    "tokenType": "Bearer",
    "expiresIn": 1800,
    "user": {
      "id": 1,
      "email": "user@example.com",
      "nickname": "kim",
      "role": "USER",
      "lastLoginAt": "2026-08-07T09:00:00Z"
    }
  },
  "meta": {}
}
```

**에러 예시** (`401 UNAUTHORIZED` — 자격 증명 불일치)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "UNAUTHORIZED",
    "message": "이메일 또는 비밀번호가 올바르지 않습니다.",
    "details": []
  },
  "meta": {}
}
```

> Access Token 갱신은 `POST /api/v1/auth/refresh` (요청 본문 `{ "refreshToken": "..." }`)로 처리하며, Refresh Token 폐기는 `POST /api/v1/auth/logout`으로 처리한다.

---

#### GET `/api/v1/users/me` — 내 정보

현재 인증된 사용자의 프로필과 설정을 조회한다. (Auth: JWT)

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "id": 1,
    "email": "user@example.com",
    "nickname": "kim",
    "role": "USER",
    "lastLoginAt": "2026-08-07T09:00:00Z",
    "createdAt": "2026-08-07T09:00:00Z",
    "settings": {
      "preferredModel": "glm-5.2",
      "defaultPeriod": "1Y",
      "timezone": "Asia/Seoul",
      "notificationEnabled": true,
      "notificationLeadDays": 1,
      "theme": "DARK"
    }
  },
  "meta": {}
}
```

---

#### PUT `/api/v1/users/me/settings` — 설정 변경

사용자 설정을 갱신한다. 부분 갱신을 지원하며, 생략된 필드는 기존 값을 유지한다. (Auth: JWT)

**요청 본문**

```json
{
  "preferredModel": "mimo-v2.5-pro",
  "defaultPeriod": "6M",
  "timezone": "Asia/Seoul",
  "notificationEnabled": false,
  "notificationLeadDays": 3,
  "theme": "DARK"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `preferredModel` | string | N | 선호 AI 모델 (`glm-5.2` / `glm-5-turbo` / `mimo-v2.5-pro`) |
| `defaultPeriod` | string | N | 기본 조회 기간 (`1M`/`3M`/`6M`/`1Y`/`5Y`) |
| `timezone` | string | N | IANA 타임존 (예: `Asia/Seoul`) |
| `notificationEnabled` | boolean | N | 알림 활성 여부 |
| `notificationLeadDays` | integer | N | 이벤트 N일 전 알림 (0~14) |
| `theme` | string | N | UI 테마 (`LIGHT` / `DARK`) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "preferredModel": "mimo-v2.5-pro",
    "defaultPeriod": "6M",
    "timezone": "Asia/Seoul",
    "notificationEnabled": false,
    "notificationLeadDays": 3,
    "theme": "DARK"
  },
  "meta": {}
}
```

**에러 예시** (`400 INVALID_PARAMETER` — 잘못된 기본 기간)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "INVALID_PARAMETER",
    "message": "요청 파라미터가 유효하지 않습니다.",
    "details": [ { "field": "defaultPeriod", "reason": "지원 기간은 1M/3M/6M/1Y/5Y 입니다." } ]
  },
  "meta": {}
}
```

---

#### GET `/api/v1/users/me/watchlist` — 관심 지표 목록

대시보드 상단 고정용 관심 지표 목록을 조회한다. 각 항목에 최신값이 포함된다. (Auth: JWT)

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "indicatorCode": "SPREAD_10Y_2Y",
        "indicatorName": "미국 10Y-2Y 금리차",
        "displayOrder": 0,
        "latest": {
          "value": 0.19,
          "observedAt": "2026-08-06T00:00:00Z",
          "prevValue": 0.15,
          "change": 0.04,
          "changePct": 26.67
        }
      },
      {
        "indicatorCode": "DXY",
        "indicatorName": "Dollar Index",
        "displayOrder": 1,
        "latest": {
          "value": 104.09,
          "observedAt": "2026-08-07T08:00:00Z",
          "prevValue": 104.21,
          "change": -0.12,
          "changePct": -0.12
        }
      }
    ]
  },
  "meta": {}
}
```

---

#### POST `/api/v1/users/me/watchlist` — 관심 지표 추가

관심 지표에 지표를 추가한다. (Auth: JWT)

**요청 본문**

```json
{
  "indicatorCode": "GOLD",
  "displayOrder": 2
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `indicatorCode` | string | Y | 추가할 지표 코드 |
| `displayOrder` | integer | N | 표시 순서 (미지정 시 맨 뒤) |

**응답 예시** (`201 Created`)

```json
{
  "success": true,
  "data": {
    "indicatorCode": "GOLD",
    "indicatorName": "금",
    "displayOrder": 2,
    "createdAt": "2026-08-07T09:20:00Z"
  },
  "meta": {}
}
```

**에러 예시** (`409 DUPLICATE_RESOURCE` — 이미 등록된 지표)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "DUPLICATE_RESOURCE",
    "message": "이미 등록된 관심 지표입니다.",
    "details": [ { "field": "indicatorCode", "reason": "GOLD 는 이미 관심 지표에 등록되어 있습니다." } ]
  },
  "meta": {}
}
```

> 관심 지표 삭제는 `DELETE /api/v1/users/me/watchlist/{indicatorCode}`로 처리한다.

---

### 3.6 Admin/Collection API (Data Collection Context — 관리자용)

> 모든 엔드포인트는 `ADMIN` 권한이 필요하다. (Auth: JWT, role=ADMIN)

#### GET `/api/v1/admin/collections/jobs` — 수집 작업 이력

수집 작업(CollectionJob)의 성공·실패·재시도 이력을 조회한다. 운영 모니터링·재처리 판단에 사용된다. (Auth: JWT (ADMIN))

**Query 파라미터**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---------|------|------|--------|------|
| `source` | string | N | - | 소스 코드 필터 (`FRED` / `TREASURY` / `BLS` / `BEA` / `MARKET`) |
| `status` | string | N | - | 상태 필터 (`PENDING` / `RUNNING` / `SUCCESS` / `RETRYING` / `FAILED` / `SKIPPED`) |
| `from` | string | N | - | 시작 시각 필터 (ISO 8601) |
| `to` | string | N | - | 종료 시각 필터 (ISO 8601) |
| `page` | integer | N | 1 | 페이지 번호 |
| `size` | integer | N | 20 | 페이지당 항목 수 (max 100) |

**응답 예시** (`200 OK`)

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 5001,
        "sourceCode": "FRED",
        "seriesCode": "DGS10",
        "status": "SUCCESS",
        "retryCount": 0,
        "startedAt": "2026-08-07T02:00:00Z",
        "finishedAt": "2026-08-07T02:00:03Z",
        "durationMs": 3210,
        "rawCount": 250,
        "errorMessage": null
      },
      {
        "id": 5000,
        "sourceCode": "MARKET",
        "seriesCode": null,
        "status": "FAILED",
        "retryCount": 3,
        "startedAt": "2026-08-07T01:00:00Z",
        "finishedAt": "2026-08-07T01:01:30Z",
        "durationMs": 90000,
        "rawCount": 0,
        "errorMessage": "HTTP 429 Too Many Requests"
      }
    ]
  },
  "meta": { "page": 1, "size": 20, "totalCount": 152, "totalPages": 8, "hasNext": true }
}
```

---

#### POST `/api/v1/admin/collections/trigger` — 수집 수동 실행

특정 소스·시리즈의 수집을 수동으로 트리거한다. 수집은 비동기로 실행되며 즉시 작업 ID를 반환한다. (Auth: JWT (ADMIN))

**요청 본문**

```json
{
  "sourceCode": "FRED",
  "seriesCode": "DGS10"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `sourceCode` | string | Y | 수집할 소스 코드 (`FRED`/`TREASURY`/`BLS`/`BEA`/`MARKET`) |
| `seriesCode` | string | N | 소스 기준 시리즈 코드 (미지정 시 소스 전체 수집) |

**응답 예시** (`202 Accepted`)

```json
{
  "success": true,
  "data": {
    "jobId": 5002,
    "sourceCode": "FRED",
    "seriesCode": "DGS10",
    "status": "PENDING",
    "createdAt": "2026-08-07T09:30:00Z"
  },
  "meta": {}
}
```

**에러 예시** (`503 COLLECTION_IN_PROGRESS` — 동일 시리즈 수집 진행 중)

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "COLLECTION_IN_PROGRESS",
    "message": "동일 시리즈의 수집 작업이 이미 진행 중입니다.",
    "details": []
  },
  "meta": {}
}
```

---

## 4. Rate Limiting 정책

**적용 방식**
- IP 단위 또는 사용자(JWT) 단위로 **슬라이딩 윈도우** 방식의 요청 한도를 적용한다.
- 초과 시 `429 RATE_LIMITED` 응답과 `Retry-After` 헤더를 반환한다.

| 리소스 | 단위 | 한도 | 비고 |
|--------|------|------|------|
| Dashboard API (indicators) | IP | 120 req/min | 읽기 전용, 캐시 적용으로 완화 |
| Dashboard API (indicators) | 사용자 | 300 req/min | 인증 사용자 상한 |
| 시계열(`series`) | 사용자 | 60 req/min | 다운스트림 부하 보호 |
| AI Chat (메시지 전송) | 사용자 | 10 req/min | LLM 비용 보호 |
| AI Chat (SSE 연결) | 사용자 | 3 동시 연결 | 스트리밍 연결 수 제한 |
| Report 생성 | 사용자 | 5 req/hour | LLM 비용 보호 |
| Auth (register/login) | IP | 5 req/min | 무차별 대입 방어 |
| Admin/Collection | 사용자(ADMIN) | 10 req/hour | 수동 트리거 제한 |

**응답 헤더**

```
X-RateLimit-Limit: 60
X-RateLimit-Remaining: 42
X-RateLimit-Reset: 1723046400
Retry-After: 18
```

- `X-RateLimit-*` 헤더는 모든 응답에 포함한다.
- `Retry-After`(초)는 `429` 응답에만 포함한다.

**예외 처리**
- 스케줄러 내부 수집 요청은 외부 Rate Limiting에 포함되지 않는다 (인프라 내부 채널 분리).
- 외부 데이터 소스(FRED 등)의 rate limit은 Adapter별 재시도/Backoff로 처리한다 (ARCHITECTURE.md §4.2).

---

## 5. API 보안 고려사항

| # | 항목 | 적용 방안 |
|---|------|----------|
| 1 | **전송 암호화** | 모든 API는 HTTPS(TLS 1.2+)로만 서비스한다. Nginx 리버스 프록시에서 TLS 종료, HTTP는 301 리다이렉트. |
| 2 | **인증·인가** | JWT Bearer 인증(§2.6). Access Token 30분, Refresh Token 14일. Refresh Token은 저장 시 해시 처리하고 탈취 시 폐기 가능해야 한다. |
| 3 | **비밀번호 보안** | BCrypt(비용 계수 10+) 해시 저장. 평문 저장 금지, 로그·응답에 비밀번호 노출 금지. 로그인 실패 횟수 기반 지연/잠금 정책 적용. |
| 4 | **비밀·키 관리** | FRED API 키, JWT Secret, LLM API 키 등은 환경변수/Secret 관리로만 주입. 소스코드 커밋 금지, GitGuardian 등 커밋 가드 적용(PRD R5). |
| 5 | **프롬프트 인젝션 방어** | 시스템 프롬프트에 "제공된 데이터 외 추측 금지" 등 Role 제약 명시. 사용자 입력 길이 한도(예: 2,000자)와 데이터 영역·사용자 입력 영역 구분(DELIMITER). (ARCHITECTURE.md §5.3) |
| 6 | **입력 검증** | 모든 입력에 대해 타입·길이·범위·형식(Bean Validation) 검증. JSON 파싱 오류는 `400 INVALID_REQUEST`. |
| 7 | **소유권 검증** | 채팅 세션·리포트·사용자 설정 등 개인 리소스는 현재 인증 사용자의 `user_id`와 일치하는지 서버에서 반드시 검증한다. 타인 리소스는 `404 RESOURCE_NOT_FOUND`로 응답하여 존재 여부를 노출하지 않는다. |
| 8 | **CORS** | 허용 Origin 화이트리스트 방식으로 제한. 자격 증명을 포함한 요청은 지정된 Origin만 허용. |
| 9 | **CSRF** | JWT Bearer 기반이므로 쿠키 기반 세션에 비해 CSRF 노출이 낮지만, 토큰은 반드시 `Authorization` 헤더로만 전달하고 쿠키 저장·자동 전송을 금지한다. |
| 10 | **Rate Limiting** | §4 정책에 따라 인증·채팅·리포트 생성 한도를 적용해 무차별 대입·비용 남용 방지. |
| 11 | **페이로드 제한** | 요청 본문 크기 상한(예: 1MB) 적용, 초과 시 `413 PAYLOAD_TOO_LARGE`. |
| 12 | **오류 정보 최소화** | 서버 내부 예외 메시지·스택은 응답에 포함하지 않고 로그로만 기록한다. 표준 에러 코드(§2.4)만 반환한다. |
| 13 | **감사(Audit) 로깅** | 인증 실패, 관리자 수집 트리거, 데이터 삭제 등 민감 동작은 사용자·IP·시각·결과를 JSON 로그로 기록한다. |
| 14 | **SSE 인증** | 스트리밍 연결도 `Authorization` 헤더로 인증한다. 브라우저 SSE 제약 대비 토큰을 쿼리 파라미터로 전달하는 경우 반드시 짧은 유효기간(수 분)의 일회용 토큰을 사용한다. |
| 15 | **보안 헤더** | `Strict-Transport-Security`, `X-Content-Type-Options`, `X-Frame-Options` 등 보안 응답 헤더를 전역 적용한다. |

---

*본 문서는 PRD의 API 요구사항(FR-4~FR-10)과 ARCHITECTURE.md의 Bounded Context별 외부 통신 정의, DB_SCHEMA.md의 테이블 구조를 기반으로 작성되었다. 엔드포인트 추가·변경 시 ADR과 이 문서를 함께 갱신한다.*
