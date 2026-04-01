# FDS API 테스트 가이드

## 목차

1. [환경 준비](#1-환경-준비)
2. [테스트 실행](#2-테스트-실행)
3. [테스트 구성](#3-테스트-구성)
4. [테스트 범위 및 한계](#4-테스트-범위-및-한계)

---

## 1. 환경 준비

```bash
pip install pytest httpx
```

모델 파일(`models/fds_model.weights.h5`)과 DB 연결 없이 실행 가능합니다.
테스트는 lifespan, DB, DQN 모델을 모두 mock으로 대체합니다.

---

## 2. 테스트 실행

### 전체 실행

```bash
# 프로젝트 루트에서
pytest tests/test_main.py -v
```

### TensorFlow 경고 제거

```bash
TF_CPP_MIN_LOG_LEVEL=3 pytest tests/test_main.py -v
```

### 특정 클래스만 실행

```bash
# 특징 벡터 변환 테스트만
pytest tests/test_main.py::TestBuildFeatureVector -v

# period 검증 테스트만
pytest tests/test_main.py::TestPeriodValidation -v

# 엔드포인트 테스트만
pytest tests/test_main.py::TestBatchAnalyze -v
```

### 특정 테스트만 실행

```bash
pytest tests/test_main.py::TestBatchAnalyze::test_정상_응답_구조 -v
```

---

## 3. 테스트 구성

총 24개 테스트 케이스로 구성됩니다.

### TestBuildFeatureVector (8개)

`_build_feature_vector` 함수의 단위 테스트입니다.
DB 집계값 딕셔너리를 17차원 정규화 벡터로 올바르게 변환하는지 검증합니다.

| 테스트명 | 검증 내용 |
|---|---|
| `test_반환_shape_17차원` | 출력 벡터 shape == (17,) |
| `test_반환_dtype_float32` | 출력 dtype == float32 |
| `test_모든_값_0이상` | 모든 특징값 ≥ 0.0 |
| `test_is_weekend_주말` | day_of_week=5 → is_weekend=1.0 |
| `test_is_weekend_평일` | day_of_week=2 → is_weekend=0.0 |
| `test_None값_처리` | NULL 집계값 → 예외 없이 0으로 처리 |
| `test_store_concentration_ratio_클리핑` | 1.0 초과 값 → 1.0으로 클리핑 |
| `test_monthly_allowance_used_ratio_클리핑` | 1.0 초과 값 → 1.0으로 클리핑 |

### TestPeriodValidation (6개)

`BatchAnalyzeRequest`의 `period` 필드 검증 테스트입니다.

| 테스트명 | 입력 | 기대 결과 |
|---|---|---|
| `test_정상_period` | `"202603"` | 200 |
| `test_빈_문자열` | `""` | 422 |
| `test_4자리_연도만` | `"2026"` | 422 |
| `test_문자_포함` | `"2026ab"` | 422 |
| `test_period_누락` | `{}` | 422 |
| `test_8자리` | `"20260301"` | 422 |

### TestHealthCheck (2개)

`GET /health` 엔드포인트 테스트입니다.

| 테스트명 | 검증 내용 |
|---|---|
| `test_모델_미로드_상태` | `model_loaded == false` |
| `test_모델_로드_상태` | `model_loaded == true` |

### TestBatchAnalyze (8개)

`POST /fds/batch/analyze` 엔드포인트 테스트입니다.

| 테스트명 | 검증 내용 |
|---|---|
| `test_정상_응답_구조` | period, analyzedCount, results 필드 존재 |
| `test_결과_필드_구조` | transactionId, action, actionId, riskScore, qValues 필드 존재 |
| `test_action_값_범위` | action ∈ {APPROVE, MANUAL_REVIEW, BLOCK}, actionId ∈ {0, 1, 2} |
| `test_riskScore_범위` | 0.0 ≤ riskScore ≤ 1.0 |
| `test_qValues_3개` | qValues 길이 == 3 |
| `test_빈_결과` | 해당 월 거래 없을 때 analyzedCount == 0 |
| `test_모델_미로드_503` | 모델 미로드 시 503, errorCode == MODEL_NOT_LOADED |
| `test_복수_거래_처리` | 5건 입력 → analyzedCount == 5 |

---

## 4. 테스트 범위 및 한계

### 현재 테스트 범위

- DB 없이 동작하는 단위 테스트 및 mock 기반 통합 테스트
- 입력 검증, 응답 구조, 에러 처리 검증

### 현재 테스트에서 제외된 항목

| 항목 | 이유 |
|---|---|
| `_fetch_payment_features` (DB 쿼리) | 실제 DB 연결 필요 |
| `_save_fds_log` (FDS Log 저장) | 실제 DB 연결 필요 |
| 실제 DQN 모델 추론 정확도 | 모델 파일 필요, `evaluator.py`로 별도 검증 |

DB 연결이 확보된 이후에는 통합 테스트를 별도로 작성하는 것을 권장합니다.