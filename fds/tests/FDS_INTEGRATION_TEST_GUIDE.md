# FDS 통합 테스트 가이드

mock 기반 단위 테스트([TEST_GUIDE.md](./TEST_GUIDE.md))와 달리,
실제 PostgreSQL DB와 학습된 DQN 모델을 사용하여 FDS 탐지 시나리오를 End-to-End로 검증합니다.

## 목차

1. [사전 요구사항](#1-사전-요구사항)
2. [테스트 데이터 주입](#2-테스트-데이터-주입)
3. [FDS 서버 실행](#3-fds-서버-실행)
4. [배치 API 호출](#4-배치-api-호출)
5. [fds_log 결과 검증](#5-fds_log-결과-검증)
6. [시나리오별 탐지 조건 및 예상 결과](#6-시나리오별-탐지-조건-및-예상-결과)
7. [시간 민감 시나리오 주의사항](#7-시간-민감-시나리오-주의사항)

---

## 1. 사전 요구사항

| 항목 | 조건 |
|---|---|
| PostgreSQL | 실행 중, `donatedb` DB 생성 완료 |
| Flyway 마이그레이션 | 백엔드 기동 후 V0~V6 완료 상태 |
| store_api_test_data.sql | 기주입 완료 (account_id 1, 2, 3 존재) |
| DQN 모델 | `fds/models/fds_model.weights.h5` 존재 |
| Python 가상환경 | `fds/.venv` 활성화 상태 |

> store_api_test_data.sql이 없으면 account_id=1(지역), 3(가맹점)에 대한 FK가 없어 INSERT가 실패합니다.

---

## 2. 테스트 데이터 주입

`fds_test_data.sql`에는 5가지 탐지 시나리오용 계정과 트랜잭션이 포함되어 있습니다.

```bash
# psql로 직접 실행
psql -U ssafy -d donatedb -f backend/src/main/resources/mock/store_api_test_data.sql
psql -U ssafy -d donatedb -f backend/src/main/resources/mock/fds_test_data.sql
```

또는 psql 접속 후:

```sql
\i backend/src/main/resources/mock/store_api_test_data.sql
\i backend/src/main/resources/mock/fds_test_data.sql
```

데이터 주입 확인:

```sql
SELECT user_id, email, role_type FROM users WHERE user_id >= 60001 ORDER BY user_id;
-- 60001~60006 총 6명 조회되어야 함

SELECT transaction_type, COUNT(*) FROM transactions
WHERE sender_id >= 60001 OR receiver_id >= 60001
GROUP BY transaction_type;
-- DISTRIBUTION 5건, PAYMENT 19건
```

---

## 3. FDS 서버 실행

```bash
# 프로젝트 루트에서
source fds/.venv/bin/activate

# .env 확인 (DB_URL 설정 필수)
cat fds/.env
# DB_URL=postgresql://ssafy:ssafy1234@localhost:5432/donatedb

uvicorn --app-dir fds/app main:app --reload
# 서버: http://127.0.0.1:8000
# API 문서: http://127.0.0.1:8000/docs
```

모델 로드 확인:

```bash
curl http://127.0.0.1:8000/health
# {"status":"ok","model_loaded":true, ...}
```

`model_loaded: false`이면 배치 실행 시 503 에러가 발생합니다.

---

## 4. 배치 API 호출

**⚠️ 시간 민감 시나리오가 있습니다. [7번 주의사항](#7-시간-민감-시나리오-주의사항)을 먼저 확인하세요.**

```bash
curl -X POST http://127.0.0.1:8000/fds/batch/analyze \
     -H "Content-Type: application/json" \
     -d '{"period": "202603"}'
```

또는 Swagger UI: `http://127.0.0.1:8000/docs` → `POST /fds/batch/analyze`

정상 응답 예시:

```json
{
  "period": "202603",
  "analyzedCount": 19,
  "results": [
    {
      "transactionId": 401,
      "action": "BLOCK",
      "actionId": 2,
      "riskScore": 0.94,
      "qValues": [-3.12, 1.05, 2.87]
    },
    ...
  ]
}
```

---

## 5. fds_log 결과 검증

배치 실행 후 DB에서 직접 확인합니다.

### 전체 결과 요약

```sql
SELECT status, COUNT(*) AS count
FROM fds_log
WHERE transaction_id BETWEEN 401 AND 419
GROUP BY status;
```

기대값:

| status | count |
|---|---|
| APPROVED | 4 |
| REJECTED | 15 |

### 시나리오별 확인

```sql
-- STORE_CONCENTRATION (tx 401~404)
SELECT transaction_id, status FROM fds_log
WHERE transaction_id BETWEEN 401 AND 404
ORDER BY transaction_id;

-- FAST_DRAIN (tx 405~408)
SELECT transaction_id, status FROM fds_log
WHERE transaction_id BETWEEN 405 AND 408
ORDER BY transaction_id;

-- COLLUSION (tx 409)
SELECT transaction_id, status FROM fds_log
WHERE transaction_id = 409;

-- ABNORMAL_FREQUENCY (tx 410~415)
SELECT transaction_id, status FROM fds_log
WHERE transaction_id BETWEEN 410 AND 415
ORDER BY transaction_id;

-- NORMAL (tx 416~419)
SELECT transaction_id, status FROM fds_log
WHERE transaction_id BETWEEN 416 AND 419
ORDER BY transaction_id;
```

---

## 6. 시나리오별 탐지 조건 및 예상 결과

| 시나리오 | 사용자 | tx_id | 탐지 조건 | 예상 결과 |
|---|---|---|---|---|
| STORE_CONCENTRATION | 60001 | 401~404 | concentration=100% ≥ 80% + used_ratio=90% ≥ 70% | REJECTED |
| FAST_DRAIN | 60002 | 405~408 | used_ratio=90% ≥ 80% + days≈2 ≤ 3 + 24h건수=4 ≥ 4 | REJECTED |
| COLLUSION | 60003 | 409 | amount=150,000 ≥ 100,000 + concentration=100% + used_ratio=75% ≥ 70% + days≈2 ≤ 5 | REJECTED |
| ABNORMAL_FREQUENCY | 60004 | 410~415 | 24h건수=6 ≥ 6 + 마지막결제≈10분 ≤ 1hr | REJECTED |
| NORMAL | 60005 | 416~419 | concentration=50% < 80% + used_ratio=44% < 70% | APPROVED |

### monthly_allowance_used_ratio 계산 기준

```
used_ratio = 해당 period의 PAYMENT 합계 / 해당 period의 DISTRIBUTION 합계
```

| 사용자 | DISTRIBUTION | PAYMENT 합계 | used_ratio |
|---|---|---|---|
| 60001 | 50,000 | 45,000 | 90% |
| 60002 | 50,000 | 45,000 | 90% |
| 60003 | 200,000 | 150,000 | 75% |
| 60004 | 50,000 | 30,000 | 60% |
| 60005 | 50,000 | 22,000 | 44% |

---

## 7. 시간 민감 시나리오 주의사항

일부 탐지 조건은 `NOW()` 기준 상대 시간으로 계산됩니다.
**fds_test_data.sql을 실행한 직후 배치를 호출해야** 정상적으로 탐지됩니다.

| 시나리오 | 조건 | 제한 시간 |
|---|---|---|
| FAST_DRAIN | `payments_last_24h ≥ 4` | SQL 실행 후 **24시간 이내** |
| ABNORMAL_FREQUENCY | `payments_last_24h ≥ 6` + `last_payment_hours_ago ≤ 1` | SQL 실행 후 **1시간 이내** |

시간이 지난 경우 SQL을 재실행한 뒤 배치를 호출하면 됩니다:

```sql
-- 기존 데이터 삭제 후 재주입
DELETE FROM fds_log WHERE transaction_id BETWEEN 401 AND 419;
DELETE FROM transactions WHERE transaction_id BETWEEN 301 AND 419;
DELETE FROM users WHERE user_id BETWEEN 60001 AND 60006;
DELETE FROM accounts WHERE account_id BETWEEN 60001 AND 60006;

-- 재주입
\i backend/src/main/resources/mock/fds_test_data.sql
```
