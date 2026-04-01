"""
리플로우 FDS API 테스트
대상: app/main.py

테스트 구성:
    1. _build_feature_vector  — DB 집계값 → 17차원 벡터 변환
    2. BatchAnalyzeRequest    — period 형식 검증
    3. GET /health            — 모델 로드 상태 응답
    4. POST /fds/batch/analyze — 정상 / 빈 결과 / 모델 미로드 / 잘못된 period
"""

import sys
import os
from contextlib import asynccontextmanager

import numpy as np
import pytest
from fastapi.testclient import TestClient
from unittest.mock import MagicMock, patch

# app 디렉토리를 import 경로에 추가
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "app"))

from dqn_model import DQNAgent


# ──────────────────────────────────────────────
# lifespan mock — 모델/DB 파일 로드 없이 앱 시작
# ──────────────────────────────────────────────


@asynccontextmanager
async def _mock_lifespan(app):
    yield


# ──────────────────────────────────────────────
# 픽스처
# ──────────────────────────────────────────────


@pytest.fixture
def client():
    """모델/DB 미로드 상태의 TestClient (lifespan mock)"""
    with patch("main.lifespan", _mock_lifespan):
        import main

        main.app.router.lifespan_context = _mock_lifespan
        with TestClient(main.app, raise_server_exceptions=False) as c:
            yield c


@pytest.fixture
def client_with_model():
    """모델과 DB가 mock으로 주입된 TestClient"""
    mock_agent = MagicMock(spec=DQNAgent)
    mock_agent.get_q_values.return_value = np.array([2.5, -1.0, -3.0], dtype=np.float32)
    mock_engine = MagicMock()

    with patch("main.lifespan", _mock_lifespan):
        import main

        main.app.router.lifespan_context = _mock_lifespan

        with (
            patch.object(main, "_agent", mock_agent),
            patch.object(main, "_normalizer", MagicMock()),
            patch.object(main, "_engine", mock_engine),
        ):
            with TestClient(main.app, raise_server_exceptions=False) as c:
                yield c, mock_agent, mock_engine


@pytest.fixture
def sample_db_row():
    """정상 DB 집계값 샘플"""
    return {
        "transaction_id": 10001,
        "amount": 50_000,
        "hour_of_day": 14,
        "day_of_week": 2,
        "beneficiary_registered_days": 180,
        "total_spent_this_month": 120_000,
        "payment_count_total": 25,
        "avg_payment_amount": 48_000,
        "last_payment_hours_ago": 36,
        "payments_last_24h": 1,
        "payments_last_7d": 3,
        "payments_last_30d": 10,
        "store_concentration_ratio": 0.4,
        "unique_stores_30d": 5,
        "monthly_allowance_used_ratio": 0.35,
        "days_since_monthly_grant": 12,
        "store_category_diversity": 3,
        "monthly_allowance": 350_000,
    }


# _build_feature_vector 직접 임포트
import main as _main

_build_feature_vector = _main._build_feature_vector


# ──────────────────────────────────────────────
# 1. _build_feature_vector 단위 테스트
# ──────────────────────────────────────────────


class TestBuildFeatureVector:

    def test_반환_shape_17차원(self, sample_db_row):
        vec = _build_feature_vector(sample_db_row)
        assert vec.shape == (17,)

    def test_반환_dtype_float32(self, sample_db_row):
        vec = _build_feature_vector(sample_db_row)
        assert vec.dtype == np.float32

    def test_모든_값_0이상(self, sample_db_row):
        vec = _build_feature_vector(sample_db_row)
        assert (vec >= 0.0).all(), f"음수 값 존재: {vec}"

    def test_is_weekend_주말(self, sample_db_row):
        """day_of_week=5(토) → is_weekend=1.0"""
        sample_db_row["day_of_week"] = 5
        vec = _build_feature_vector(sample_db_row)
        assert vec[3] == 1.0

    def test_is_weekend_평일(self, sample_db_row):
        """day_of_week=2(수) → is_weekend=0.0"""
        sample_db_row["day_of_week"] = 2
        vec = _build_feature_vector(sample_db_row)
        assert vec[3] == 0.0

    def test_None값_처리(self, sample_db_row):
        """NULL 집계값(None)이 있어도 예외 없이 0으로 처리"""
        sample_db_row["last_payment_hours_ago"] = None
        sample_db_row["monthly_allowance_used_ratio"] = None
        vec = _build_feature_vector(sample_db_row)
        assert vec.shape == (17,)

    def test_store_concentration_ratio_클리핑(self, sample_db_row):
        """0~1 범위를 초과하는 값은 클리핑"""
        sample_db_row["store_concentration_ratio"] = 1.5
        vec = _build_feature_vector(sample_db_row)
        assert vec[12] <= 1.0

    def test_monthly_allowance_used_ratio_클리핑(self, sample_db_row):
        """소진 비율이 1 초과해도 1.0으로 클리핑"""
        sample_db_row["monthly_allowance_used_ratio"] = 1.3
        vec = _build_feature_vector(sample_db_row)
        assert vec[14] <= 1.0


# ──────────────────────────────────────────────
# 2. BatchAnalyzeRequest — period 검증
# ──────────────────────────────────────────────


class TestPeriodValidation:

    def test_정상_period(self, client_with_model):
        client, mock_agent, mock_engine = client_with_model
        with patch("main._fetch_payment_features", return_value=[]):
            resp = client.post("/fds/batch/analyze", json={"period": "202603"})
        assert resp.status_code == 200

    def test_빈_문자열(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.post("/fds/batch/analyze", json={"period": ""})
        assert resp.status_code == 422

    def test_4자리_연도만(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.post("/fds/batch/analyze", json={"period": "2026"})
        assert resp.status_code == 422

    def test_문자_포함(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.post("/fds/batch/analyze", json={"period": "2026ab"})
        assert resp.status_code == 422

    def test_period_누락(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.post("/fds/batch/analyze", json={})
        assert resp.status_code == 422

    def test_8자리(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.post("/fds/batch/analyze", json={"period": "20260301"})
        assert resp.status_code == 422


# ──────────────────────────────────────────────
# 3. GET /health
# ──────────────────────────────────────────────


class TestHealthCheck:

    def test_모델_미로드_상태(self, client):
        resp = client.get("/health")
        assert resp.status_code == 200
        body = resp.json()
        assert body["status"] == "ok"
        assert body["model_loaded"] is False

    def test_모델_로드_상태(self, client_with_model):
        client, _, _ = client_with_model
        resp = client.get("/health")
        assert resp.status_code == 200
        body = resp.json()
        assert body["status"] == "ok"
        assert body["model_loaded"] is True


# ──────────────────────────────────────────────
# 4. POST /fds/batch/analyze
# ──────────────────────────────────────────────


class TestBatchAnalyze:

    def test_정상_응답_구조(self, client_with_model, sample_db_row):
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[sample_db_row]):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        assert resp.status_code == 200
        body = resp.json()
        assert body["period"] == "202603"
        assert body["analyzedCount"] == 1
        assert len(body["results"]) == 1

    def test_결과_필드_구조(self, client_with_model, sample_db_row):
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[sample_db_row]):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        result = resp.json()["results"][0]
        assert "transactionId" in result
        assert "action" in result
        assert "actionId" in result
        assert "riskScore" in result
        assert "qValues" in result

    def test_action_값_범위(self, client_with_model, sample_db_row):
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[sample_db_row]):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        result = resp.json()["results"][0]
        assert result["action"] in ("APPROVE", "MANUAL_REVIEW", "BLOCK")
        assert result["actionId"] in (0, 1, 2)

    def test_riskScore_범위(self, client_with_model, sample_db_row):
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[sample_db_row]):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        risk = resp.json()["results"][0]["riskScore"]
        assert 0.0 <= risk <= 1.0

    def test_qValues_3개(self, client_with_model, sample_db_row):
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[sample_db_row]):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        q_vals = resp.json()["results"][0]["qValues"]
        assert len(q_vals) == 3

    def test_빈_결과(self, client_with_model):
        """해당 월 PAYMENT 거래 없을 때 analyzedCount=0"""
        client, _, _ = client_with_model
        with patch("main._fetch_payment_features", return_value=[]):
            resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        assert resp.status_code == 200
        body = resp.json()
        assert body["analyzedCount"] == 0
        assert body["results"] == []

    def test_모델_미로드_503(self, client):
        """모델 미로드 시 503 반환"""
        resp = client.post("/fds/batch/analyze", json={"period": "202603"})
        assert resp.status_code == 503
        assert resp.json()["detail"]["errorCode"] == "MODEL_NOT_LOADED"

    def test_복수_거래_처리(self, client_with_model, sample_db_row):
        """복수 거래 처리 시 analyzedCount 일치 확인"""
        client, _, _ = client_with_model
        rows = [{**sample_db_row, "transaction_id": i} for i in range(5)]
        with patch("main._fetch_payment_features", return_value=rows):
            with patch("main._save_fds_log"):
                resp = client.post("/fds/batch/analyze", json={"period": "202603"})

        assert resp.json()["analyzedCount"] == 5
        assert len(resp.json()["results"]) == 5
