"""
리플로우 FDS FastAPI 서버
설계 기준: Batch_API_v4, ERD_v4

엔드포인트:
    GET  /health              모델 로드 상태 확인
    POST /fds/batch/analyze   월별 일괄 이상 탐지 (Spring 스케줄러 호출)

호출 구조 (Batch_API_v4 § 1):
    Spring 스케줄러 → POST /fds/batch/analyze { "period": "yyyymm" }
    FastAPI → DB 직접 조회 → 거래별 DQN 판정 → FDS Log 저장 → 200 OK
"""

import os
import sys
import math
from contextlib import asynccontextmanager
from datetime import datetime
from typing import Optional

# 어느 디렉토리에서 실행해도 로컬 모듈(dqn_model 등)을 찾을 수 있도록
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from dotenv import load_dotenv
from pathlib import Path

load_dotenv(dotenv_path=Path(__file__).parent.parent / ".env")

import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.responses import JSONResponse
from pydantic import BaseModel, field_validator
from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine

from dqn_model import DQNAgent
from feature_engineering import FeatureNormalizer
from reward_function import Action

# ──────────────────────────────────────────────
# 환경 변수
# ──────────────────────────────────────────────

DB_URL = os.environ.get(
    "DB_URL",
    "postgresql+psycopg2://root:password@localhost:5432/reflow",
)
MODEL_PATH = os.environ.get(
    "MODEL_PATH",
    os.path.join(os.path.dirname(__file__), "..", "models", "fds_model.weights.h5"),
)

# ──────────────────────────────────────────────
# 전역 상태
# ──────────────────────────────────────────────

_agent: Optional[DQNAgent] = None
_normalizer: Optional[FeatureNormalizer] = None
_engine: Optional[Engine] = None


# ──────────────────────────────────────────────
# 앱 라이프사이클 — 모델 및 DB 초기화
# ──────────────────────────────────────────────


@asynccontextmanager
async def lifespan(app: FastAPI):
    global _agent, _normalizer, _engine

    # DQN 모델 로드
    _agent = DQNAgent()
    _agent.load(MODEL_PATH)
    _normalizer = FeatureNormalizer()
    print(f"FDS 모델 로드 완료: {MODEL_PATH}")

    # DB 연결
    _engine = create_engine(DB_URL, pool_pre_ping=True)
    print("DB 연결 완료")

    yield

    # 서버 종료 시 정리
    if _engine:
        _engine.dispose()


app = FastAPI(
    title="리플로우 FDS API",
    version="1.0.0",
    lifespan=lifespan,
)


# ──────────────────────────────────────────────
# 요청 / 응답 스키마
# ──────────────────────────────────────────────


class BatchAnalyzeRequest(BaseModel):
    period: str  # yyyymm 형식

    @field_validator("period")
    @classmethod
    def validate_period(cls, v: str) -> str:
        if not v or len(v) != 6 or not v.isdigit():
            raise ValueError("period는 yyyymm 형식의 6자리 숫자여야 합니다")
        return v


class TransactionResult(BaseModel):
    transactionId: int
    action: str
    actionId: int
    riskScore: float
    qValues: list[float]


class BatchAnalyzeResponse(BaseModel):
    period: str
    analyzedCount: int
    results: list[TransactionResult]


# ──────────────────────────────────────────────
# DB 집계 쿼리
# ──────────────────────────────────────────────


def _fetch_payment_features(engine: Engine, period: str) -> list[dict]:
    """
    해당 월 PAYMENT 거래의 특징값을 DB에서 직접 집계합니다.
    (Batch_API_v4 § 1 — FastAPI DB 직접 조회 방식)

    수혜자의 월간 결제 패턴을 집계하여 Feature_Engineering_v2의
    17개 특징에 대응하는 원본값을 반환합니다.
    """
    query = text(
        """
        SELECT
            t.transaction_id                                              AS transaction_id,
            t.token_amount                                                AS amount,
            EXTRACT(HOUR FROM t.created_at)                              AS hour_of_day,
            EXTRACT(DOW FROM t.created_at) - 1                           AS day_of_week,

            -- days since beneficiary account was created
            EXTRACT(DAY FROM NOW() - a.created_at)                       AS beneficiary_registered_days,

            -- cumulative spending this month
            SUM(t2.token_amount) OVER (
                PARTITION BY t.sender_id
            )                                                             AS total_spent_this_month,

            -- total payment count (all time)
            COUNT(t3.transaction_id) OVER (
                PARTITION BY t.sender_id
            )                                                             AS payment_count_total,

            -- average payment amount this month
            AVG(t2.token_amount) OVER (
                PARTITION BY t.sender_id
            )                                                             AS avg_payment_amount,

            -- hours since last payment
            EXTRACT(EPOCH FROM (
                t.created_at - LAG(t.created_at) OVER (
                    PARTITION BY t.sender_id ORDER BY t.created_at
                )
            )) / 3600                                                     AS last_payment_hours_ago,

            -- payment count in last 24 hours
            SUM(CASE
                WHEN t4.created_at >= t.created_at - INTERVAL '24 hours'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.sender_id)                         AS payments_last_24h,

            -- payment count in last 7 days
            SUM(CASE
                WHEN t4.created_at >= t.created_at - INTERVAL '7 days'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.sender_id)                         AS payments_last_7d,

            -- payment count in last 30 days
            SUM(CASE
                WHEN t4.created_at >= t.created_at - INTERVAL '30 days'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.sender_id)                         AS payments_last_30d,

            -- store concentration: ratio of top store to total payments this month
            MAX(store_cnt.cnt) OVER (PARTITION BY t.sender_id)::float
                / NULLIF(COUNT(t2.transaction_id) OVER (PARTITION BY t.sender_id), 0)
                                                                          AS store_concentration_ratio,

            -- unique stores visited in last 30 days
            COALESCE(uniq_stores.unique_stores_30d, 0)                   AS unique_stores_30d,

            -- monthly allowance usage ratio (approx based on transactions)
            SUM(t2.token_amount) OVER (PARTITION BY t.sender_id)
                / NULLIF(alloc.monthly_allowance, 0)                     AS monthly_allowance_used_ratio,

            -- days elapsed since the 1st of this month (grant date)
            EXTRACT(DAY FROM t.created_at) - 1                           AS days_since_monthly_grant,

            -- store category diversity: unique categories in last 30 days
            COALESCE(cat_div.store_category_diversity, 0)                AS store_category_diversity,

            -- monthly allowance total (for denormalization)
            alloc.monthly_allowance

        FROM transactions t
        JOIN users u
            ON u.user_id = t.sender_id
        JOIN accounts a
            ON a.account_id = u.user_id

        -- same beneficiary payments this month (total_spent, avg, count)
        LEFT JOIN transactions t2
            ON t2.sender_id = t.sender_id
            AND t2.transaction_type = 'PAYMENT'
            AND t2.period = :period

        -- all-time payments (payment_count_total)
        LEFT JOIN transactions t3
            ON t3.sender_id = t.sender_id
            AND t3.transaction_type = 'PAYMENT'

        -- last 30 days payments (frequency, store diversity)
        LEFT JOIN transactions t4
            ON t4.sender_id = t.sender_id
            AND t4.transaction_type = 'PAYMENT'
            AND t4.created_at >= t.created_at - INTERVAL '30 days'

        -- store category
        LEFT JOIN users store_u
            ON store_u.user_id = t.receiver_id
        LEFT JOIN store_categories sc
            ON sc.category_code = store_u.category_code

        -- per-store count this month (for concentration ratio)
        LEFT JOIN (
            SELECT sender_id, COUNT(*) AS cnt
            FROM transactions
            WHERE transaction_type = 'PAYMENT' AND period = :period
            GROUP BY sender_id, receiver_id
        ) store_cnt ON store_cnt.sender_id = t.sender_id

        -- monthly allowance approx (based on DISTRIBUTION transactions)
        LEFT JOIN (
            SELECT receiver_id, SUM(token_amount) AS monthly_allowance
            FROM transactions
            WHERE transaction_type = 'DISTRIBUTION' AND period = :period
            GROUP BY receiver_id
        ) alloc ON alloc.receiver_id = t.sender_id

        -- unique stores in last 30 days (DISTINCT not supported in window functions)
        LEFT JOIN (
            SELECT sender_id, COUNT(DISTINCT receiver_id) AS unique_stores_30d
            FROM transactions
            WHERE transaction_type = 'PAYMENT'
              AND created_at >= NOW() - INTERVAL '30 days'
            GROUP BY sender_id
        ) uniq_stores ON uniq_stores.sender_id = t.sender_id

        -- store category diversity in last 30 days
        LEFT JOIN (
            SELECT tx.sender_id, COUNT(DISTINCT sc2.category_code) AS store_category_diversity
            FROM transactions tx
            LEFT JOIN users su ON su.user_id = tx.receiver_id
            LEFT JOIN store_categories sc2 ON sc2.category_code = su.category_code
            WHERE tx.transaction_type = 'PAYMENT'
              AND tx.created_at >= NOW() - INTERVAL '30 days'
            GROUP BY tx.sender_id
        ) cat_div ON cat_div.sender_id = t.sender_id

        WHERE t.transaction_type = 'PAYMENT'
          AND t.period = :period
    """
    )

    with engine.connect() as conn:
        rows = conn.execute(query, {"period": period}).mappings().all()

    return [dict(row) for row in rows]


# ──────────────────────────────────────────────
# 특징 벡터 변환 (정규화)
# ──────────────────────────────────────────────


def _build_feature_vector(row: dict) -> np.ndarray:
    """
    DB 집계값 → 17차원 정규화 특징 벡터 변환.
    Feature_Engineering_v2 § 3 정규화 방식 적용.
    """

    def log1p_norm(v: float, d: float) -> float:
        return math.log1p(max(float(v or 0), 0.0)) / d

    def clip01(v: float) -> float:
        return max(0.0, min(1.0, float(v or 0)))

    dow = int(row.get("day_of_week") or 0)
    is_weekend = float(dow >= 5)

    features = [
        log1p_norm(row.get("amount", 0), 15.0),  # 0
        int(row.get("hour_of_day") or 0) / 23.0,  # 1
        max(dow, 0) / 6.0,  # 2
        is_weekend,  # 3
        log1p_norm(row.get("beneficiary_registered_days", 0), 8.0),  # 4
        log1p_norm(row.get("total_spent_this_month", 0), 15.0),  # 5
        log1p_norm(row.get("payment_count_total", 0), 5.0),  # 6
        log1p_norm(row.get("avg_payment_amount", 0), 15.0),  # 7
        log1p_norm(row.get("last_payment_hours_ago", 0), 5.0),  # 8
        log1p_norm(row.get("payments_last_24h", 0), 3.0),  # 9
        log1p_norm(row.get("payments_last_7d", 0), 4.0),  # 10
        log1p_norm(row.get("payments_last_30d", 0), 5.0),  # 11
        clip01(row.get("store_concentration_ratio", 0)),  # 12
        log1p_norm(row.get("unique_stores_30d", 0), 3.0),  # 13
        clip01(row.get("monthly_allowance_used_ratio", 0)),  # 14
        max(float(row.get("days_since_monthly_grant") or 0), 0.0) / 31.0,  # 15
        log1p_norm(row.get("store_category_diversity", 0), 3.0),  # 16
    ]
    return np.array(features, dtype=np.float32)


# ──────────────────────────────────────────────
# FDS Log 저장
# ──────────────────────────────────────────────


def _save_fds_log(engine: Engine, transaction_id: int, action: str) -> None:
    """
    FDS Log 테이블에 판정 결과를 저장합니다. (ERD_v4 FDS Log 스키마 기준)

    APPROVE  → 상태 = APPROVED
    MANUAL_REVIEW / BLOCK → 상태 = REJECTED
    """
    status = "APPROVED" if action == "APPROVE" else "REJECTED"

    upsert = text(
        """
        INSERT INTO fds_log (transaction_id, status, created_at)
        VALUES (:tx_id, :status, :detected_at)
        ON CONFLICT (transaction_id) DO UPDATE SET
            status = EXCLUDED.status,
            created_at = EXCLUDED.created_at
    """
    )

    with engine.begin() as conn:
        conn.execute(
            upsert,
            {
                "tx_id": transaction_id,
                "status": status,
                "detected_at": datetime.now(),
            },
        )


# ──────────────────────────────────────────────
# 엔드포인트
# ──────────────────────────────────────────────


@app.get("/health")
def health_check():
    """모델 로드 상태 및 서버 상태 확인"""
    return {
        "status": "ok",
        "model_loaded": _agent is not None,
        "model_path": MODEL_PATH,
    }


@app.post("/fds/batch/analyze", response_model=BatchAnalyzeResponse)
def batch_analyze(request: BatchAnalyzeRequest):
    """
    월별 일괄 이상 탐지. (Batch_API_v4 § 3)

    1. DB에서 해당 월 PAYMENT 거래 수집 및 집계값 산출
    2. 거래별 DQN 모델 판정
    3. FDS Log 저장
    4. 결과 반환
    """
    if _agent is None or _normalizer is None:
        raise HTTPException(
            status_code=503,
            detail={
                "errorCode": "MODEL_NOT_LOADED",
                "message": "FDS 모델이 로드되지 않았습니다",
            },
        )
    if _engine is None:
        raise HTTPException(
            status_code=500,
            detail={
                "errorCode": "INTERNAL_ERROR",
                "message": "DB 연결이 초기화되지 않았습니다",
            },
        )

    # 1. DB 조회
    try:
        rows = _fetch_payment_features(_engine, request.period)
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail={
                "errorCode": "INTERNAL_ERROR",
                "message": f"DB 조회 실패: {str(e)}",
            },
        )

    if not rows:
        return BatchAnalyzeResponse(
            period=request.period,
            analyzedCount=0,
            results=[],
        )

    # 2. 거래별 판정
    results = []
    for row in rows:
        try:
            state = _build_feature_vector(row)
            q_vals = _agent.get_q_values(state)
            action = int(np.argmax(q_vals))
            action_name = Action(action).name

            # risk_score: APPROVE Q값이 낮을수록 이상 의심 높음
            q_min, q_max = float(q_vals.min()), float(q_vals.max())
            q_range = q_max - q_min if q_max != q_min else 1.0
            risk = 1.0 - (float(q_vals[Action.APPROVE.value]) - q_min) / q_range
            risk = round(max(0.0, min(1.0, risk)), 4)

            # 3. FDS Log 저장
            _save_fds_log(_engine, row["transaction_id"], action_name)

            results.append(
                TransactionResult(
                    transactionId=int(row["transaction_id"]),
                    action=action_name,
                    actionId=action,
                    riskScore=risk,
                    qValues=[round(float(v), 4) for v in q_vals],
                )
            )

        except Exception as e:
            raise HTTPException(
                status_code=500,
                detail={
                    "errorCode": "INTERNAL_ERROR",
                    "message": f"거래 {row.get('transaction_id')} 처리 실패: {str(e)}",
                },
            )

    return BatchAnalyzeResponse(
        period=request.period,
        analyzedCount=len(results),
        results=results,
    )


@app.exception_handler(Exception)
async def global_exception_handler(request, exc):
    return JSONResponse(
        status_code=500,
        content={"errorCode": "INTERNAL_ERROR", "message": str(exc)},
    )
