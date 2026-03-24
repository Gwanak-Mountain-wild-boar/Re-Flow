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
import math
from contextlib import asynccontextmanager
from datetime import datetime
from typing import Optional

from dotenv import load_dotenv

load_dotenv()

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
            t.거래_ID                                                    AS transaction_id,
            t.토큰량                                                      AS amount,
            EXTRACT(HOUR FROM t.생성일시)                                  AS hour_of_day,
            EXTRACT(DOW FROM t.생성일시) - 1                               AS day_of_week,

            -- 수혜자 등록 경과일
            EXTRACT(DAY FROM NOW() - u.생성일시)                           AS beneficiary_registered_days,

            -- 이번 달 누적 소비
            SUM(t2.토큰량) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS total_spent_this_month,

            -- 누적 결제 횟수
            COUNT(t3.거래_ID) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS payment_count_total,

            -- 평균 결제 금액
            AVG(t2.토큰량) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS avg_payment_amount,

            -- 마지막 결제 경과 시간
            EXTRACT(EPOCH FROM (
                t.생성일시 - LAG(t.생성일시) OVER (
                    PARTITION BY t.송신_소유자_ID ORDER BY t.생성일시
                )
            )) / 3600                                                     AS last_payment_hours_ago,

            -- 최근 24시간 결제 횟수
            SUM(CASE
                WHEN t4.생성일시 >= t.생성일시 - INTERVAL '24 hours'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.송신_소유자_ID)                       AS payments_last_24h,

            -- 최근 7일 결제 횟수
            SUM(CASE
                WHEN t4.생성일시 >= t.생성일시 - INTERVAL '7 days'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.송신_소유자_ID)                       AS payments_last_7d,

            -- 최근 30일 결제 횟수
            SUM(CASE
                WHEN t4.생성일시 >= t.생성일시 - INTERVAL '30 days'
                THEN 1 ELSE 0
            END) OVER (PARTITION BY t.송신_소유자_ID)                       AS payments_last_30d,

            -- 가맹점 집중도: 이번 달 최다 가맹점 비율
            MAX(store_cnt.cnt) / COUNT(t2.거래_ID) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS store_concentration_ratio,

            -- 최근 30일 고유 가맹점 수
            COUNT(DISTINCT t4.수신_소유자_ID) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS unique_stores_30d,

            -- 월 지급 토큰 소비 비율 (Allocation.소비양 / Allocation.토큰양)
            -- 온체인 집계값은 별도 조회 필요 — 현재 transactions 기반 근사값 사용
            SUM(t2.토큰량) OVER (PARTITION BY t.송신_소유자_ID)
                / NULLIF(alloc.monthly_allowance, 0)                     AS monthly_allowance_used_ratio,

            -- 이번 달 지급일(1일)로부터 경과 일수
            EXTRACT(DAY FROM t.생성일시) - 1                               AS days_since_monthly_grant,

            -- 업종 다양성: 최근 30일 고유 업종 수
            COUNT(DISTINCT sc.카테고리_코드) OVER (
                PARTITION BY t.송신_소유자_ID
            )                                                             AS store_category_diversity,

            -- 월 지급 총액 (역정규화용)
            alloc.monthly_allowance

        FROM transactions t
        JOIN users u
            ON u.사용자_ID = t.송신_소유자_ID

        -- 이번 달 동일 수혜자 결제 (total_spent, avg, count)
        LEFT JOIN transactions t2
            ON t2.송신_소유자_ID = t.송신_소유자_ID
            AND t2.거래_타입 = 'PAYMENT'
            AND t2.기간 = :period

        -- 전체 누적 결제 (payment_count_total)
        LEFT JOIN transactions t3
            ON t3.송신_소유자_ID = t.송신_소유자_ID
            AND t3.거래_타입 = 'PAYMENT'

        -- 최근 30일 결제 (빈도, 가맹점 다양성)
        LEFT JOIN transactions t4
            ON t4.송신_소유자_ID = t.송신_소유자_ID
            AND t4.거래_타입 = 'PAYMENT'
            AND t4.생성일시 >= t.생성일시 - INTERVAL '30 days'

        -- 가맹점 업종
        LEFT JOIN users store_u
            ON store_u.사용자_ID = t.수신_소유자_ID
        LEFT JOIN store_categories sc
            ON sc.카테고리_코드 = store_u.카테고리_코드

        -- 가맹점별 건수 (집중도 계산용)
        LEFT JOIN (
            SELECT 송신_소유자_ID, COUNT(*) AS cnt
            FROM transactions
            WHERE 거래_타입 = 'PAYMENT' AND 기간 = :period
            GROUP BY 송신_소유자_ID, 수신_소유자_ID
        ) store_cnt ON store_cnt.송신_소유자_ID = t.송신_소유자_ID

        -- 월 지급 총액 근사 (DISTRIBUTION 거래 기준)
        LEFT JOIN (
            SELECT 수신_소유자_ID, SUM(토큰량) AS monthly_allowance
            FROM transactions
            WHERE 거래_타입 = 'DISTRIBUTION' AND 기간 = :period
            GROUP BY 수신_소유자_ID
        ) alloc ON alloc.수신_소유자_ID = t.송신_소유자_ID

        WHERE t.거래_타입 = 'PAYMENT'
          AND t.기간 = :period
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
        INSERT INTO "FDS Log" (거래_ID, 상태, 이상_탐지_완료_시점)
        VALUES (:tx_id, :status, :detected_at)
        ON CONFLICT (거래_ID) DO UPDATE SET
            상태 = EXCLUDED.상태,
            이상_탐지_완료_시점 = EXCLUDED.이상_탐지_완료_시점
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
