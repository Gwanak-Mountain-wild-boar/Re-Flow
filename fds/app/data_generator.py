"""
리플로우 FDS 시뮬레이션 데이터 생성기
설계 기준: Data_Generation_v4, Feature_Engineering_v2

각 레코드는 단건 결제가 아닌 수혜자의 월간 결제 패턴 스냅샷을 나타냅니다.
모든 이상 시나리오는 수혜자-가맹점 공모를 전제로 합니다.
"""

import numpy as np
import pandas as pd
from dataclasses import dataclass
from enum import IntEnum


# ──────────────────────────────────────────────
# 레이블 정의 (Data_Generation_v4 § 5)
# ──────────────────────────────────────────────
class Label(IntEnum):
    NORMAL = 0  # 정상 거래
    STORE_CONCENTRATION = 1  # 가맹점 집중 공모
    COLLUSION = 2  # 수혜자-가맹점 담합 현금화
    ABNORMAL_FREQUENCY = 3  # 단시간 연속 허위 결제
    FAST_DRAIN = 4  # 지급 직후 공모 현금화


LABEL_NAMES = {
    Label.NORMAL: "NORMAL",
    Label.STORE_CONCENTRATION: "STORE_CONCENTRATION",
    Label.COLLUSION: "COLLUSION",
    Label.ABNORMAL_FREQUENCY: "ABNORMAL_FREQUENCY",
    Label.FAST_DRAIN: "FAST_DRAIN",
}

# ──────────────────────────────────────────────
# 클래스 불균형 비율 (Data_Generation_v4 § 2)
# ──────────────────────────────────────────────
CLASS_RATIOS = {
    Label.NORMAL: 0.970,
    Label.STORE_CONCENTRATION: 0.010,
    Label.COLLUSION: 0.005,
    Label.ABNORMAL_FREQUENCY: 0.010,
    Label.FAST_DRAIN: 0.005,
}


@dataclass
class GeneratorConfig:
    """데이터 생성 설정"""

    total_samples: int = 100_000  # 총 생성 건수
    random_seed: int = 42
    noise_std: float = 0.02  # 특징값에 추가하는 미세 노이즈 (과적합 방지)


class ReFlowDataGenerator:
    """
    리플로우 FDS 시뮬레이션 데이터 생성기.

    Feature_Engineering_v2의 17개 특징을 기반으로
    Data_Generation_v4의 시나리오별 수치 조건에 따라 데이터를 생성합니다.
    """

    # 17개 특징명 (Feature_Engineering_v2 § 3)
    FEATURE_COLS = [
        "amount_normalized",  # 0
        "hour_of_day",  # 1
        "day_of_week",  # 2
        "is_weekend",  # 3
        "beneficiary_registered_days",  # 4
        "total_spent_this_month",  # 5
        "payment_count_total",  # 6
        "avg_payment_amount",  # 7
        "last_payment_hours_ago",  # 8
        "payments_last_24h",  # 9
        "payments_last_7d",  # 10
        "payments_last_30d",  # 11
        "store_concentration_ratio",  # 12
        "unique_stores_30d",  # 13
        "monthly_allowance_used_ratio",  # 14
        "days_since_monthly_grant",  # 15
        "store_category_diversity",  # 16
    ]

    def __init__(self, config: GeneratorConfig = None):
        self.config = config or GeneratorConfig()
        self.rng = np.random.default_rng(self.config.random_seed)

    # ──────────────────────────────────────────
    # 공개 메서드
    # ──────────────────────────────────────────

    def generate(self) -> pd.DataFrame:
        """전체 데이터셋 생성 후 셔플하여 반환"""
        total = self.config.total_samples
        frames = []

        for label, ratio in CLASS_RATIOS.items():
            n = round(total * ratio)
            rows = self._generate_scenario(label, n)
            frames.append(rows)

        df = pd.concat(frames, ignore_index=True)
        df = df.sample(frac=1, random_state=self.config.random_seed).reset_index(
            drop=True
        )

        # 파생 특징 추가 (Feature_Engineering_v2 § 5)
        df = self._add_derived_features(df)

        return df

    def split(
        self, df: pd.DataFrame
    ) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame]:
        """
        Train 70% / Validation 15% / Test 15% stratified split
        (Data_Generation_v4 § 6)
        """
        from sklearn.model_selection import train_test_split

        train_df, temp_df = train_test_split(
            df,
            test_size=0.30,
            stratify=df["label"],
            random_state=self.config.random_seed,
        )
        val_df, test_df = train_test_split(
            temp_df,
            test_size=0.50,  # temp의 절반 → 전체의 15%
            stratify=temp_df["label"],
            random_state=self.config.random_seed,
        )
        return train_df, val_df, test_df

    # ──────────────────────────────────────────
    # 시나리오별 생성 라우터
    # ──────────────────────────────────────────

    def _generate_scenario(self, label: Label, n: int) -> pd.DataFrame:
        dispatch = {
            Label.NORMAL: self._gen_normal,
            Label.STORE_CONCENTRATION: self._gen_store_concentration,
            Label.COLLUSION: self._gen_collusion,
            Label.ABNORMAL_FREQUENCY: self._gen_abnormal_frequency,
            Label.FAST_DRAIN: self._gen_fast_drain,
        }
        rows = dispatch[label](n)
        rows["label"] = int(label)
        rows["label_name"] = LABEL_NAMES[label]
        return rows

    # ──────────────────────────────────────────
    # 정규화 헬퍼 (Feature_Engineering_v2 § 3)
    # ──────────────────────────────────────────

    def _norm_log(self, values: np.ndarray, divisor: float) -> np.ndarray:
        """log1p 정규화: log1p(x) / divisor"""
        return np.log1p(values) / divisor

    def _norm_amount(self, amounts: np.ndarray) -> np.ndarray:
        return self._norm_log(amounts, 15.0)

    def _uniform(self, low, high, n) -> np.ndarray:
        return self.rng.uniform(low, high, n)

    def _randint(self, low, high, n) -> np.ndarray:
        return self.rng.integers(low, high + 1, n).astype(float)

    def _noise(self, arr: np.ndarray) -> np.ndarray:
        """미세 노이즈 추가 (과적합 방지). 0 이상 유지."""
        return np.clip(
            arr + self.rng.normal(0, self.config.noise_std, arr.shape), 0.0, None
        )

    def _base_time_features(self, n: int) -> dict:
        """시간 관련 기본 특징 (모든 시나리오 공통)"""
        hour = self._randint(0, 23, n)
        dow = self._randint(0, 6, n)
        is_wknd = (dow >= 5).astype(float)
        return {
            "hour_of_day": hour / 23.0,
            "day_of_week": dow / 6.0,
            "is_weekend": is_wknd,
        }

    # ──────────────────────────────────────────
    # § 3.1  정상 시나리오
    # ──────────────────────────────────────────

    def _gen_normal(self, n: int) -> pd.DataFrame:
        """
        일관된 소액 분산 소비 패턴.
        monthly_allowance_used_ratio는 경과 일수에 비례한 정상 소진 속도.
        """
        time_feats = self._base_time_features(n)

        # 등록 경과일: 30 ~ 730일
        reg_days = self._uniform(30, 730, n)

        # 결제 금액: 3,000 ~ 50,000원
        amounts = self._uniform(3_000, 50_000, n)

        # 이번 달 총 소비 (정상 소진 속도 반영)
        days_grant = self._uniform(1, 30, n)
        used_ratio = np.clip(
            days_grant / 30 * self._uniform(0.4, 0.8, n), 0.0, 1.0  # 경과 비례 소진
        )
        monthly_spent = amounts * self._uniform(3, 10, n)  # 복수 건의 합산 근사

        # 누적 결제 횟수
        pmt_total = self._randint(10, 200, n).astype(float)

        # 단기 빈도: 정상 범위
        p24h = self._randint(0, 2, n).astype(float)
        p7d = self._randint(1, 7, n).astype(float)
        p30d = self._randint(4, 20, n).astype(float)

        # 가맹점 분산
        conc = self._uniform(0.2, 0.6, n)
        uniq = self._randint(3, 10, n).astype(float)
        catdiv = self._randint(2, 5, n).astype(float)

        # 마지막 결제 경과 시간: 24 ~ 168시간
        last_h = self._uniform(24, 168, n)

        data = {
            "amount_normalized": self._noise(self._norm_amount(amounts)),
            "beneficiary_registered_days": self._noise(self._norm_log(reg_days, 8.0)),
            "total_spent_this_month": self._noise(self._norm_amount(monthly_spent)),
            "payment_count_total": self._noise(self._norm_log(pmt_total, 5.0)),
            "avg_payment_amount": self._noise(self._norm_amount(amounts)),
            "last_payment_hours_ago": self._noise(self._norm_log(last_h, 5.0)),
            "payments_last_24h": self._noise(self._norm_log(p24h, 3.0)),
            "payments_last_7d": self._noise(self._norm_log(p7d, 4.0)),
            "payments_last_30d": self._noise(self._norm_log(p30d, 5.0)),
            "store_concentration_ratio": self._noise(conc),
            "unique_stores_30d": self._noise(self._norm_log(uniq, 3.0)),
            "monthly_allowance_used_ratio": self._noise(used_ratio),
            "days_since_monthly_grant": days_grant / 31.0,
            "store_category_diversity": self._noise(self._norm_log(catdiv, 3.0)),
        }
        data.update(time_feats)
        return pd.DataFrame(data)[self.FEATURE_COLS]

    # ──────────────────────────────────────────
    # § 3.2  가맹점 집중 사용 (공모 의심)
    # ──────────────────────────────────────────

    def _gen_store_concentration(self, n: int) -> pd.DataFrame:
        """
        store_concentration_ratio ≥ 0.8  (primary)
        AND (used_ratio ≥ 0.7 OR p24h ≥ 4 OR (days ≤ 5 AND used_ratio ≥ 0.5))
        """
        time_feats = self._base_time_features(n)

        reg_days = self._uniform(30, 730, n)
        amounts = self._uniform(10_000, 80_000, n)

        # primary: 집중도 높은 가맹점 이용
        conc = self._uniform(0.8, 1.0, n)
        uniq = self._randint(1, 2, n).astype(float)
        catdiv = np.ones(n)  # 단일 업종

        # 보조 조건 3가지 중 하나 이상 만족 — 각 샘플에 랜덤 배정
        choice = self.rng.integers(0, 3, n)  # 0: 빠른소진, 1: 고빈도, 2: 초기소진

        # 조건 0: used_ratio ≥ 0.7
        days_grant_0 = self._uniform(1, 30, n)
        used_ratio_0 = self._uniform(0.7, 1.0, n)
        p24h_0 = self._randint(0, 3, n).astype(float)

        # 조건 1: p24h ≥ 4
        days_grant_1 = self._uniform(1, 30, n)
        used_ratio_1 = self._uniform(0.3, 0.7, n)
        p24h_1 = self._randint(4, 8, n).astype(float)

        # 조건 2: days ≤ 5 AND used_ratio ≥ 0.5
        days_grant_2 = self._uniform(1, 5, n)
        used_ratio_2 = self._uniform(0.5, 0.9, n)
        p24h_2 = self._randint(1, 3, n).astype(float)

        # 조건에 따라 최종 값 선택
        days_grant = np.where(
            choice == 0, days_grant_0, np.where(choice == 1, days_grant_1, days_grant_2)
        )
        used_ratio = np.where(
            choice == 0, used_ratio_0, np.where(choice == 1, used_ratio_1, used_ratio_2)
        )
        p24h = np.where(choice == 0, p24h_0, np.where(choice == 1, p24h_1, p24h_2))

        p7d = self._randint(5, 15, n).astype(float)
        p30d = self._randint(10, 25, n).astype(float)
        monthly_spent = amounts * p30d * self._uniform(0.5, 1.0, n)
        last_h = self._uniform(1, 24, n)
        pmt_total = self._randint(5, 100, n).astype(float)

        data = {
            "amount_normalized": self._noise(self._norm_amount(amounts)),
            "beneficiary_registered_days": self._noise(self._norm_log(reg_days, 8.0)),
            "total_spent_this_month": self._noise(self._norm_amount(monthly_spent)),
            "payment_count_total": self._noise(self._norm_log(pmt_total, 5.0)),
            "avg_payment_amount": self._noise(self._norm_amount(amounts)),
            "last_payment_hours_ago": self._noise(self._norm_log(last_h, 5.0)),
            "payments_last_24h": self._noise(self._norm_log(p24h, 3.0)),
            "payments_last_7d": self._noise(self._norm_log(p7d, 4.0)),
            "payments_last_30d": self._noise(self._norm_log(p30d, 5.0)),
            "store_concentration_ratio": self._noise(conc),
            "unique_stores_30d": self._noise(self._norm_log(uniq, 3.0)),
            "monthly_allowance_used_ratio": self._noise(np.clip(used_ratio, 0.0, 1.0)),
            "days_since_monthly_grant": days_grant / 31.0,
            "store_category_diversity": self._noise(self._norm_log(catdiv, 3.0)),
        }
        data.update(time_feats)
        return pd.DataFrame(data)[self.FEATURE_COLS]

    # ──────────────────────────────────────────
    # § 3.3  담합 (수혜자-가맹점 현금화 공모)
    # ──────────────────────────────────────────

    def _gen_collusion(self, n: int) -> pd.DataFrame:
        """
        amount ≥ 100,000원 (primary)
        AND conc ≥ 0.9 AND used_ratio ≥ 0.7 AND days ≤ 5
        """
        time_feats = self._base_time_features(n)

        reg_days = self._uniform(30, 730, n)

        # primary: 고액 단건
        amounts = self._uniform(100_000, 300_000, n)

        # 보조 조건 (모두 충족)
        conc = self._uniform(0.9, 1.0, n)
        uniq = np.ones(n)  # 단일 가맹점
        catdiv = np.ones(n)  # 단일 업종
        used_ratio = self._uniform(0.7, 1.0, n)
        days_grant = self._uniform(1, 5, n)
        p24h = self._randint(3, 8, n).astype(float)
        p7d = self._randint(5, 15, n).astype(float)
        p30d = self._randint(8, 20, n).astype(float)
        monthly_spent = amounts * p30d * self._uniform(0.7, 1.0, n)
        last_h = self._uniform(0.5, 6, n)
        pmt_total = self._randint(3, 50, n).astype(float)

        data = {
            "amount_normalized": self._noise(self._norm_amount(amounts)),
            "beneficiary_registered_days": self._noise(self._norm_log(reg_days, 8.0)),
            "total_spent_this_month": self._noise(self._norm_amount(monthly_spent)),
            "payment_count_total": self._noise(self._norm_log(pmt_total, 5.0)),
            "avg_payment_amount": self._noise(self._norm_amount(amounts)),
            "last_payment_hours_ago": self._noise(self._norm_log(last_h, 5.0)),
            "payments_last_24h": self._noise(self._norm_log(p24h, 3.0)),
            "payments_last_7d": self._noise(self._norm_log(p7d, 4.0)),
            "payments_last_30d": self._noise(self._norm_log(p30d, 5.0)),
            "store_concentration_ratio": self._noise(conc),
            "unique_stores_30d": self._noise(self._norm_log(uniq, 3.0)),
            "monthly_allowance_used_ratio": self._noise(np.clip(used_ratio, 0.0, 1.0)),
            "days_since_monthly_grant": days_grant / 31.0,
            "store_category_diversity": self._noise(self._norm_log(catdiv, 3.0)),
        }
        data.update(time_feats)
        return pd.DataFrame(data)[self.FEATURE_COLS]

    # ──────────────────────────────────────────
    # § 3.4  비정상 빈도 (단시간 연속 허위 결제)
    # ──────────────────────────────────────────

    def _gen_abnormal_frequency(self, n: int) -> pd.DataFrame:
        """
        payments_last_24h ≥ 6 (primary)
        AND last_payment_hours_ago ≤ 1
        """
        time_feats = self._base_time_features(n)

        reg_days = self._uniform(30, 730, n)

        # 소액 반복 패턴: 5,000 ~ 30,000원
        amounts = self._uniform(5_000, 30_000, n)

        # primary: 24h 내 6건 이상
        p24h = self._randint(6, 15, n).astype(float)
        # primary 보조: 직전 결제가 1시간 이내
        last_h = self._uniform(0.0, 1.0, n)

        p7d = self._randint(15, 30, n).astype(float)
        p30d = self._randint(20, 50, n).astype(float)
        used_ratio = self._uniform(0.4, 0.8, n)
        conc = self._uniform(0.5, 0.9, n)
        days_grant = self._uniform(1, 30, n)
        uniq = self._randint(1, 5, n).astype(float)
        catdiv = self._randint(1, 3, n).astype(float)
        monthly_spent = amounts * p30d * self._uniform(0.5, 1.0, n)
        pmt_total = self._randint(20, 200, n).astype(float)

        data = {
            "amount_normalized": self._noise(self._norm_amount(amounts)),
            "beneficiary_registered_days": self._noise(self._norm_log(reg_days, 8.0)),
            "total_spent_this_month": self._noise(self._norm_amount(monthly_spent)),
            "payment_count_total": self._noise(self._norm_log(pmt_total, 5.0)),
            "avg_payment_amount": self._noise(self._norm_amount(amounts)),
            "last_payment_hours_ago": self._noise(self._norm_log(last_h, 5.0)),
            "payments_last_24h": self._noise(self._norm_log(p24h, 3.0)),
            "payments_last_7d": self._noise(self._norm_log(p7d, 4.0)),
            "payments_last_30d": self._noise(self._norm_log(p30d, 5.0)),
            "store_concentration_ratio": self._noise(conc),
            "unique_stores_30d": self._noise(self._norm_log(uniq, 3.0)),
            "monthly_allowance_used_ratio": self._noise(np.clip(used_ratio, 0.0, 1.0)),
            "days_since_monthly_grant": days_grant / 31.0,
            "store_category_diversity": self._noise(self._norm_log(catdiv, 3.0)),
        }
        data.update(time_feats)
        return pd.DataFrame(data)[self.FEATURE_COLS]

    # ──────────────────────────────────────────
    # § 3.5  소진 속도 이상 (지급 직후 공모 현금화)
    # ──────────────────────────────────────────

    def _gen_fast_drain(self, n: int) -> pd.DataFrame:
        """
        monthly_allowance_used_ratio ≥ 0.8 (primary)
        AND days_since_monthly_grant ≤ 3 (primary)
        AND payments_last_24h ≥ 4
        """
        time_feats = self._base_time_features(n)

        reg_days = self._uniform(30, 730, n)
        amounts = self._uniform(20_000, 100_000, n)

        # primary: 지급 후 3일 이내 80% 이상 소진
        days_grant = self._uniform(1, 3, n)
        used_ratio = self._uniform(0.8, 1.0, n)

        # primary 보조: 24h 내 4건 이상
        p24h = self._randint(4, 10, n).astype(float)
        p7d = self._randint(10, 20, n).astype(float)
        p30d = self._randint(15, 30, n).astype(float)
        conc = self._uniform(0.4, 0.9, n)
        uniq = self._randint(1, 5, n).astype(float)
        catdiv = self._randint(1, 3, n).astype(float)
        monthly_spent = amounts * p30d * self._uniform(0.7, 1.0, n)
        last_h = self._uniform(0.5, 12, n)
        pmt_total = self._randint(5, 80, n).astype(float)

        data = {
            "amount_normalized": self._noise(self._norm_amount(amounts)),
            "beneficiary_registered_days": self._noise(self._norm_log(reg_days, 8.0)),
            "total_spent_this_month": self._noise(self._norm_amount(monthly_spent)),
            "payment_count_total": self._noise(self._norm_log(pmt_total, 5.0)),
            "avg_payment_amount": self._noise(self._norm_amount(amounts)),
            "last_payment_hours_ago": self._noise(self._norm_log(last_h, 5.0)),
            "payments_last_24h": self._noise(self._norm_log(p24h, 3.0)),
            "payments_last_7d": self._noise(self._norm_log(p7d, 4.0)),
            "payments_last_30d": self._noise(self._norm_log(p30d, 5.0)),
            "store_concentration_ratio": self._noise(conc),
            "unique_stores_30d": self._noise(self._norm_log(uniq, 3.0)),
            "monthly_allowance_used_ratio": self._noise(np.clip(used_ratio, 0.0, 1.0)),
            "days_since_monthly_grant": days_grant / 31.0,
            "store_category_diversity": self._noise(self._norm_log(catdiv, 3.0)),
        }
        data.update(time_feats)
        return pd.DataFrame(data)[self.FEATURE_COLS]

    # ──────────────────────────────────────────
    # 파생 특징 추가 (Feature_Engineering_v2 § 5)
    # ──────────────────────────────────────────

    def _add_derived_features(self, df: pd.DataFrame) -> pd.DataFrame:
        """
        payment_velocity_score  : 평소 일평균 대비 24h 결제 급증 비율
        spend_velocity_score    : 경과 기간 대비 소비 비율 (소진 속도 측정)
        """
        # 역정규화된 값 필요 없음 — 정규화된 값으로 비율 계산
        # payment_velocity_score
        # historical_daily_rate ≈ payment_count_total / beneficiary_registered_days
        # (정규화 상태이므로 비율 관계 유지)
        eps = 0.001
        df["payment_velocity_score"] = df["payments_last_24h"] / (
            df["payment_count_total"] / (df["beneficiary_registered_days"] + eps) + eps
        )

        # spend_velocity_score (Data_Generation_v4 § 3.5)
        df["spend_velocity_score"] = df["monthly_allowance_used_ratio"] / (
            df["days_since_monthly_grant"] + eps
        )

        return df


# ──────────────────────────────────────────────
# 실행 진입점
# ──────────────────────────────────────────────

if __name__ == "__main__":
    import os

    output_dir = os.path.join(os.path.dirname(__file__), "..", "data")
    os.makedirs(output_dir, exist_ok=True)

    config = GeneratorConfig(total_samples=100_000, random_seed=42)
    gen = ReFlowDataGenerator(config)

    print("데이터 생성 중...")
    df = gen.generate()

    print(f"전체 데이터: {len(df):,}건")
    print("\n[클래스 분포]")
    dist = df["label_name"].value_counts()
    for name, count in dist.items():
        print(f"  {name:<25} {count:>6}건  ({count/len(df)*100:.1f}%)")

    train_df, val_df, test_df = gen.split(df)
    print(f"\n[데이터셋 분리]")
    print(f"  Train : {len(train_df):>6}건")
    print(f"  Val   : {len(val_df):>6}건")
    print(f"  Test  : {len(test_df):>6}건")

    # CSV 저장
    df.to_csv(os.path.join(output_dir, "raw_data.csv"), index=False)
    train_df.to_csv(os.path.join(output_dir, "train.csv"), index=False)
    val_df.to_csv(os.path.join(output_dir, "val.csv"), index=False)
    test_df.to_csv(os.path.join(output_dir, "test.csv"), index=False)
    print(f"\nCSV 저장 완료: {output_dir}/")

    # 특징 분포 요약 (이상 vs 정상)
    print("\n[이상 vs 정상 주요 특징 평균값 비교]")
    df["is_fraud"] = (df["label"] > 0).astype(int)
    key_cols = [
        "amount_normalized",
        "payments_last_24h",
        "store_concentration_ratio",
        "monthly_allowance_used_ratio",
        "days_since_monthly_grant",
        "spend_velocity_score",
    ]
    comparison = df.groupby("is_fraud")[key_cols].mean().T
    comparison.columns = ["정상", "이상"]
    print(comparison.to_string())
