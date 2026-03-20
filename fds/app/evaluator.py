"""
리플로우 FDS 성능 평가기
설계 기준: 레퍼런스 FDS 분석 보고서 § 7

혼동 행렬 판단 기준 (레퍼런스 § 7.4):
    MANUAL_REVIEW 또는 BLOCK → Positive (이상 의심)
    APPROVE                  → Negative (정상)

목표 기준치 (레퍼런스 대비):
    Recall  ≥ 60%   (레퍼런스 24% → 개선 목표)
    F1      ≥ 0.5   (레퍼런스 0.367 → 개선 목표)
    FPR     ≤ 1.0%  (정상 가맹점 오탐 최소화)
"""

import os
from typing import Optional

import numpy as np
import pandas as pd

from dqn_model import DQNAgent
from feature_engineering import FeatureNormalizer
from reward_function import Action

# ──────────────────────────────────────────────
# 진행바 헬퍼
# FDS_ENV=local 일 때만 tqdm 활성화
# 서버 환경(미설정 또는 production)에서는 일반 이터레이터로 동작
# ──────────────────────────────────────────────

_USE_TQDM = os.environ.get("FDS_ENV", "").lower() == "local"

if _USE_TQDM:
    from tqdm import tqdm as _tqdm
else:

    def _tqdm(iterable, **kwargs):  # type: ignore[misc]
        return iterable


# ──────────────────────────────────────────────
# 목표 기준치
# ──────────────────────────────────────────────

THRESHOLDS = {
    "recall": 0.60,
    "f1": 0.50,
    "fpr": 0.01,
    "precision": 0.70,
}


class DQNEvaluator:
    """
    학습된 DQN 모델을 test.csv로 평가합니다.

    이진 분류 기준:
        Positive: MANUAL_REVIEW 또는 BLOCK (이상 의심)
        Negative: APPROVE (정상)
    """

    def __init__(self, model_path: str, data_dir: Optional[str] = None):
        self.data_dir = data_dir or os.path.join(
            os.path.dirname(__file__), "..", "data"
        )
        self.agent = DQNAgent()
        self.agent.load(model_path)
        self.normalizer = FeatureNormalizer()

    # ── 공개 메서드 ──────────────────────────────

    def evaluate(self, split: str = "test") -> dict:
        """
        지정 split(test / val / train)으로 전체 평가 실행.

        Returns: 성능 지표 dict
        """
        df = pd.read_csv(os.path.join(self.data_dir, f"{split}.csv"))
        print(f"\n[평가 데이터] {split}.csv  {len(df):,}건")

        feature_cols = FeatureNormalizer.FEATURE_NAMES
        features = df[feature_cols].values.astype(np.float32)
        labels = df["label"].values  # 0=정상, 1~4=이상

        # 전체 예측
        actions, q_values_list, risk_scores = self._predict_batch(features)

        # 이진 레이블 변환
        y_true = (np.array(labels, dtype=np.int32) > 0).astype(int)  # 1=이상, 0=정상
        y_pred = (actions != Action.APPROVE.value).astype(int)  # 1=이상 의심

        metrics = self._compute_metrics(y_true, y_pred)
        action_dist = self._action_distribution(actions)

        self._print_report(metrics, action_dist)
        self._print_threshold_check(metrics)

        return {
            "metrics": metrics,
            "action_dist": action_dist,
            "y_true": y_true,
            "y_pred": y_pred,
            "risk_scores": risk_scores,
        }

    def evaluate_by_label(self, split: str = "test") -> pd.DataFrame:
        """
        시나리오별(label_name) 세부 Recall 측정.
        어떤 공모 패턴을 잘 탐지하는지 확인합니다.
        """
        df = pd.read_csv(os.path.join(self.data_dir, f"{split}.csv"))
        feature_cols = FeatureNormalizer.FEATURE_NAMES
        features = df[feature_cols].values.astype(np.float32)

        actions, _, _ = self._predict_batch(features)
        df["predicted_action"] = actions
        df["is_detected"] = (df["predicted_action"] != Action.APPROVE.value).astype(int)

        rows = []
        for label_name, group in df.groupby("label_name"):
            total = len(group)
            detected = group["is_detected"].sum()
            recall = detected / total if total > 0 else 0.0
            rows.append(
                {
                    "label": label_name,
                    "total": total,
                    "detected": detected,
                    "recall": round(recall, 4),
                }
            )

        result = pd.DataFrame(rows).sort_values("label")
        print("\n[시나리오별 Recall]")
        print(result.to_string(index=False))
        return result

    # ── 내부 메서드 ──────────────────────────────

    def _predict_batch(
        self,
        features: np.ndarray,
    ) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
        """
        배치 전체 예측.
        risk_score: Q_APPROVE를 반전시켜 이상 의심 점수로 변환 (0~1 근사)
        """
        actions = []
        q_values_all = []
        risk_scores = []

        for state in _tqdm(features, desc="예측 중", unit="건", leave=False):
            q_vals = self.agent.get_q_values(state)
            action = int(np.argmax(q_vals))

            # risk_score: APPROVE Q값이 낮을수록 이상 의심 높음
            q_min, q_max = q_vals.min(), q_vals.max()
            q_range = q_max - q_min if q_max != q_min else 1.0
            risk = 1.0 - (q_vals[Action.APPROVE.value] - q_min) / q_range
            risk = float(np.clip(risk, 0.0, 1.0))

            actions.append(action)
            q_values_all.append(q_vals)
            risk_scores.append(risk)

        return (
            np.array(actions),
            np.array(q_values_all),
            np.array(risk_scores),
        )

    @staticmethod
    def _compute_metrics(y_true: np.ndarray, y_pred: np.ndarray) -> dict:
        """
        Accuracy / Precision / Recall / F1 / FPR 계산.
        레퍼런스 § 7.4 혼동 행렬 기준.
        """
        tp = int(((y_pred == 1) & (y_true == 1)).sum())
        tn = int(((y_pred == 0) & (y_true == 0)).sum())
        fp = int(((y_pred == 1) & (y_true == 0)).sum())
        fn = int(((y_pred == 0) & (y_true == 1)).sum())

        total = tp + tn + fp + fn
        accuracy = (tp + tn) / total if total > 0 else 0.0
        precision = tp / (tp + fp) if (tp + fp) > 0 else 0.0
        recall = tp / (tp + fn) if (tp + fn) > 0 else 0.0
        f1 = (
            2 * precision * recall / (precision + recall)
            if (precision + recall) > 0
            else 0.0
        )
        fpr = fp / (fp + tn) if (fp + tn) > 0 else 0.0

        return {
            "accuracy": round(accuracy, 4),
            "precision": round(precision, 4),
            "recall": round(recall, 4),
            "f1": round(f1, 4),
            "fpr": round(fpr, 4),
            "tp": tp,
            "tn": tn,
            "fp": fp,
            "fn": fn,
        }

    @staticmethod
    def _action_distribution(actions: np.ndarray) -> dict:
        """행동별 분포 비율 계산"""
        total = len(actions)
        dist = {}
        for action in Action:
            count = int((actions == action.value).sum())
            dist[action.name] = {
                "count": count,
                "ratio": round(count / total, 4) if total > 0 else 0.0,
            }
        return dist

    @staticmethod
    def _print_report(metrics: dict, action_dist: dict) -> None:
        """평가 결과 출력"""
        print("\n[분류 성능 지표]")
        print(f"  Accuracy  : {metrics['accuracy']  * 100:.2f}%")
        print(f"  Precision : {metrics['precision'] * 100:.2f}%")
        print(f"  Recall    : {metrics['recall']    * 100:.2f}%")
        print(f"  F1 Score  : {metrics['f1']:.4f}")
        print(f"  FPR       : {metrics['fpr']       * 100:.4f}%")

        print("\n[혼동 행렬]")
        print(f"  TP={metrics['tp']:>6}  FP={metrics['fp']:>6}")
        print(f"  FN={metrics['fn']:>6}  TN={metrics['tn']:>6}")

        print("\n[행동 분포]")
        for name, val in action_dist.items():
            bar = "█" * int(val["ratio"] * 40)
            print(f"  {name:<15} {val['ratio']*100:>6.2f}%  {bar}")

    @staticmethod
    def _print_threshold_check(metrics: dict) -> None:
        """목표 기준치 달성 여부 출력"""
        print("\n[목표 기준치 달성 여부]")
        checks = [
            ("Recall", metrics["recall"], THRESHOLDS["recall"], "≥"),
            ("F1", metrics["f1"], THRESHOLDS["f1"], "≥"),
            ("Precision", metrics["precision"], THRESHOLDS["precision"], "≥"),
            ("FPR", metrics["fpr"], THRESHOLDS["fpr"], "≤"),
        ]
        for name, value, threshold, direction in checks:
            if direction == "≥":
                passed = value >= threshold
            else:
                passed = value <= threshold
            mark = "PASS" if passed else "FAIL"
            print(f"  [{mark}] {name:<10} {value:.4f}  (목표 {direction} {threshold})")


# ──────────────────────────────────────────────
# 실행 진입점
# ──────────────────────────────────────────────

if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="리플로우 FDS 성능 평가기")
    parser.add_argument(
        "--model-path",
        type=str,
        default=os.path.join(
            os.path.dirname(__file__), "..", "models", "fds_model.weights.h5"
        ),
        help="평가할 모델 파일 경로",
    )
    args = parser.parse_args()

    if not os.path.exists(args.model_path):
        print(f"모델 파일 없음: {args.model_path}")
        print("trainer.py를 먼저 실행하세요.")
        exit(1)

    evaluator = DQNEvaluator(model_path=args.model_path)

    # 전체 성능 평가
    result = evaluator.evaluate(split="test")

    # 시나리오별 세부 Recall
    evaluator.evaluate_by_label(split="test")
