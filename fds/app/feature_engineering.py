"""
리플로우 FDS 특징 엔지니어링
설계 기준: Feature_Engineering_v2

실제 배치 처리 시 DB에서 집계된 값을 받아 17개 정규화 특징 벡터로 변환합니다.
data_generator.py 에서 이미 정규화된 값을 생성하므로,
학습 시에는 이 모듈이 아닌 generator 출력을 직접 사용합니다.

이 모듈의 주 역할: 배치 API(/fds/batch/analyze) 에서
DB 집계값 → 정규화 벡터 변환 (FastAPI 서버 구현, 배치 API 연동에서 사용)
"""

import math
from dataclasses import dataclass

import numpy as np


# ──────────────────────────────────────────────
# DB 집계값 입력 스키마
# ──────────────────────────────────────────────

@dataclass
class PaymentRecord:
    """
    DB에서 집계한 수혜자 월간 결제 패턴 원본값.
    FastAPI가 DB를 직접 조회하여 구성합니다. (Batch_API_v4 § 1)
    """
    # 기본 거래 정보
    transaction_id:   int
    amount:           float   # 결제 금액 (원)
    hour_of_day:      int     # 결제 발생 시각 (0~23)
    day_of_week:      int     # 요일 (0=월, 6=일)

    # 수혜자 이력
    beneficiary_registered_days: float   # 수혜자 등록 후 경과 일수
    total_spent_this_month:      float   # 이번 달 누적 소비 금액 (원)
    payment_count_total:         int     # 누적 결제 횟수
    avg_payment_amount:          float   # 평균 결제 금액 (원)
    last_payment_hours_ago:      float   # 마지막 결제 후 경과 시간

    # 단기 빈도
    payments_last_24h: int
    payments_last_7d:  int
    payments_last_30d: int

    # 가맹점 분포
    store_concentration_ratio: float    # 이번 달 최다 이용 가맹점 결제 비율 (0~1)
    unique_stores_30d:         int      # 최근 30일 고유 가맹점 수

    # 월 지급 관련
    monthly_allowance_used_ratio: float  # 월 지급 토큰 소비 비율 (0~1)
    days_since_monthly_grant:     float  # 이번 달 지급일(1일)로부터 경과 일수
    monthly_allowance_total:      float  # 월 지급 총액 (역정규화 시 사용)

    # 업종 다양성
    store_category_diversity: int        # 최근 30일 이용 업종 고유 수


# ──────────────────────────────────────────────
# 특징 정규화기
# ──────────────────────────────────────────────

class FeatureNormalizer:
    """
    Feature_Engineering_v2 § 3 정규화 방식 구현.

    log1p(x) / N 방식을 사용합니다.
    N은 정상 수혜자 99th 퍼센타일을 정규화 후 ≤ 1.0으로 만드는 값입니다.
    """

    # 특징명 순서 (data_generator.py의 FEATURE_COLS와 동일)
    FEATURE_NAMES = [
        "amount_normalized",            # 0
        "hour_of_day",                  # 1
        "day_of_week",                  # 2
        "is_weekend",                   # 3
        "beneficiary_registered_days",  # 4
        "total_spent_this_month",       # 5
        "payment_count_total",          # 6
        "avg_payment_amount",           # 7
        "last_payment_hours_ago",       # 8
        "payments_last_24h",            # 9
        "payments_last_7d",             # 10
        "payments_last_30d",            # 11
        "store_concentration_ratio",    # 12
        "unique_stores_30d",            # 13
        "monthly_allowance_used_ratio", # 14
        "days_since_monthly_grant",     # 15
        "store_category_diversity",     # 16
    ]

    @staticmethod
    def _log1p_norm(value: float, divisor: float) -> float:
        """log1p(x) / N 정규화. 음수 방어 포함."""
        return math.log1p(max(value, 0.0)) / divisor

    @staticmethod
    def _clip01(value: float) -> float:
        """[0, 1] 범위로 클리핑"""
        return max(0.0, min(1.0, value))

    def transform(self, record: PaymentRecord) -> np.ndarray:
        """
        PaymentRecord → 17차원 정규화 특징 벡터 변환.

        Returns
        -------
        np.ndarray, shape=(17,), dtype=float32
        """
        is_weekend = float(record.day_of_week >= 5)

        features = [
            self._log1p_norm(record.amount, 15.0),                             # 0
            record.hour_of_day / 23.0,                                         # 1
            record.day_of_week / 6.0,                                          # 2
            is_weekend,                                                         # 3
            self._log1p_norm(record.beneficiary_registered_days, 8.0),         # 4
            self._log1p_norm(record.total_spent_this_month, 15.0),             # 5
            self._log1p_norm(record.payment_count_total, 5.0),                 # 6
            self._log1p_norm(record.avg_payment_amount, 15.0),                 # 7
            self._log1p_norm(record.last_payment_hours_ago, 5.0),              # 8
            self._log1p_norm(record.payments_last_24h, 3.0),                   # 9
            self._log1p_norm(record.payments_last_7d, 4.0),                    # 10
            self._log1p_norm(record.payments_last_30d, 5.0),                   # 11
            self._clip01(record.store_concentration_ratio),                    # 12
            self._log1p_norm(record.unique_stores_30d, 3.0),                   # 13
            self._clip01(record.monthly_allowance_used_ratio),                 # 14
            record.days_since_monthly_grant / 31.0,                            # 15
            self._log1p_norm(record.store_category_diversity, 3.0),            # 16
        ]

        return np.array(features, dtype=np.float32)

    def transform_batch(self, records: list[PaymentRecord]) -> np.ndarray:
        """복수 레코드를 배치 변환. shape=(N, 17)"""
        return np.stack([self.transform(r) for r in records])

    @staticmethod
    def denormalize_amount(normalized: float) -> float:
        """
        정규화된 금액 → 실제 금액 역변환.
        학습 루프에서 reward 계산 시 실제 금액이 필요할 때 사용합니다.
            역변환: expm1(normalized × 15)
        """
        return math.expm1(normalized * 15.0)


# ──────────────────────────────────────────────
# 파생 특징 계산기
# ──────────────────────────────────────────────

class DerivedFeatureCalculator:
    """
    Feature_Engineering_v2 § 5 파생 특징 계산.

    이 클래스는 정규화된 특징 벡터가 아닌
    정규화 이전의 원본 집계값을 입력으로 받습니다.
    """

    EPS = 0.001  # 0 나누기 방지

    def payment_velocity_score(
        self,
        payments_24h:     float,
        payment_count_total: float,
        registered_days:  float,
    ) -> float:
        """
        평소 일평균 대비 최근 24시간 결제 급증 비율.
            historical_daily_rate = payment_count_total / registered_days
            score = payments_24h / (historical_daily_rate + epsilon)
        """
        daily_rate = payment_count_total / (registered_days + self.EPS)
        return payments_24h / (daily_rate + self.EPS)

    def spend_velocity_score(
        self,
        used_ratio:  float,
        days_since:  float,
    ) -> float:
        """
        지급 후 경과 기간 대비 소비 비율.
            score = used_ratio / (days_since / 30 + epsilon)
        예: 3일 내 80% 소진 → 8.0 (이상 신호)
            25일 내 80% 소진 → 0.96 (정상)
        """
        return used_ratio / (days_since / 30.0 + self.EPS)
