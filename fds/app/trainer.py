"""
리플로우 FDS DQN 학습기
설계 기준: 레퍼런스 FDS 분석 보고서 § 5

3단계 Epsilon 감쇠 전략:
    Phase 1: epsilon 1.0 → 0.3  (탐험: 다양한 경험 수집)
    Phase 2: epsilon 0.3 → 0.1  (전환: 학습과 탐험 균형)
    Phase 3: epsilon 0.1 → 0.01 (활용: 학습 내용 정제)

학습 데이터는 data_generator.py가 생성한 train.csv를 사용합니다.
각 레코드는 수혜자의 월간 결제 패턴 스냅샷(1-step MDP)입니다.
"""

import os
import time
from typing import Optional, cast

import numpy as np
import pandas as pd

from dqn_model import DQNAgent
from feature_engineering import FeatureNormalizer
from reward_function import RewardFunction

# ──────────────────────────────────────────────
# GPU 감지
# ──────────────────────────────────────────────

try:
    import tensorflow as tf

    _gpus = tf.config.list_physical_devices("GPU")
    if _gpus:
        print(f"GPU 감지: {_gpus}")
    else:
        print("GPU 없음 - CPU로 실행됩니다")
except Exception:
    pass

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
# 학습 설정
# ──────────────────────────────────────────────


class TrainerConfig:
    # 에포크 (레퍼런스 § 5.1: Phase 합산 100에포크)
    PHASE1_EPOCHS: int = 30
    PHASE2_EPOCHS: int = 40
    PHASE3_EPOCHS: int = 30

    # Epsilon 구간 (레퍼런스 § 5.2)
    EPS_START: float = 1.0
    EPS_PHASE2: float = 0.3
    EPS_PHASE3: float = 0.1
    EPS_END: float = 0.01

    # 학습 하이퍼파라미터 (레퍼런스 § 5.1)
    STEPS_PER_EPOCH: int = 1_000  # 에포크당 학습 스텝
    SAMPLE_SIZE: int = 10_000  # 에포크마다 무작위 추출할 최대 샘플 수
    GAMMA: float = 0.99
    BUFFER_SIZE: int = 10_000
    BATCH_SIZE: int = 64
    TARGET_UPDATE: int = 100  # Target Network 업데이트 주기 (스텝)

    # 경로
    DATA_DIR: str = os.path.join(os.path.dirname(__file__), "..", "data")
    MODEL_DIR: str = os.path.join(os.path.dirname(__file__), "..", "models")


# ──────────────────────────────────────────────
# 학습기
# ──────────────────────────────────────────────


class DQNTrainer:
    """
    레퍼런스 § 5 학습 루프를 리플로우 구조에 맞게 구현합니다.

    1-step MDP 구조:
        기부 거래와 달리 수혜자 결제는 월간 스냅샷 단위로 처리합니다.
        done=True로 고정하여 미래 Q값 항을 소멸시킵니다.
        next_state는 동일 state를 사용합니다 (1-step이므로 의미 없음).
    """

    def __init__(self, config: Optional[TrainerConfig] = None):
        self.cfg = config or TrainerConfig()
        self.agent = DQNAgent(
            gamma=self.cfg.GAMMA,
            target_update_freq=self.cfg.TARGET_UPDATE,
            buffer_size=self.cfg.BUFFER_SIZE,
            batch_size=self.cfg.BATCH_SIZE,
        )
        self.reward_fn = RewardFunction()
        self.normalizer = FeatureNormalizer()

    # ── 공개 메서드 ──────────────────────────────

    def train(self, save_path: Optional[str] = None) -> dict:
        """
        전체 학습 실행.
        Returns: 에포크별 손실·보상 기록 dict
        """
        os.makedirs(self.cfg.MODEL_DIR, exist_ok=True)

        if save_path is None:
            save_path = os.path.join(self.cfg.MODEL_DIR, "fds_model.weights.h5")

        print("학습 데이터 로드 중...")
        train_df = pd.read_csv(os.path.join(self.cfg.DATA_DIR, "train.csv"))
        print(f"  Train: {len(train_df):,}건")

        history = {
            "epoch": [],
            "phase": [],
            "epsilon": [],
            "loss": [],
            "avg_reward": [],
        }

        epoch_offset = 0
        phases = [
            (1, self.cfg.PHASE1_EPOCHS, self.cfg.EPS_START, self.cfg.EPS_PHASE2),
            (2, self.cfg.PHASE2_EPOCHS, self.cfg.EPS_PHASE2, self.cfg.EPS_PHASE3),
            (3, self.cfg.PHASE3_EPOCHS, self.cfg.EPS_PHASE3, self.cfg.EPS_END),
        ]

        for phase_num, n_epochs, eps_start, eps_end in phases:
            print(
                f"\n[Phase {phase_num}] {n_epochs}에포크  "
                f"epsilon {eps_start:.2f} → {eps_end:.2f}"
            )

            epoch_iter = _tqdm(
                range(n_epochs),
                desc=f"Phase {phase_num}",
                unit="ep",
                leave=True,
            )

            for ep in epoch_iter:
                # 에포크 내 선형 epsilon 감쇠
                progress = ep / max(n_epochs - 1, 1)
                epsilon = eps_start + (eps_end - eps_start) * progress

                loss, avg_reward = self._run_epoch(train_df, epsilon)

                global_epoch = epoch_offset + ep + 1
                history["epoch"].append(global_epoch)
                history["phase"].append(phase_num)
                history["epsilon"].append(round(epsilon, 4))
                history["loss"].append(round(loss, 6) if loss is not None else None)
                history["avg_reward"].append(round(avg_reward, 4))

                # tqdm postfix 또는 일반 print로 진행 상황 표시
                loss_str = f"{loss:.6f}" if loss is not None else "버퍼 미달"
                if _USE_TQDM:
                    from tqdm import tqdm as _tqdm_type

                    cast(_tqdm_type, epoch_iter).set_postfix(
                        eps=f"{epsilon:.3f}",
                        loss=loss_str,
                        reward=f"{avg_reward:.2f}",
                    )
                elif (ep + 1) % 10 == 0:
                    print(
                        f"  ep {global_epoch:>3}  "
                        f"eps={epsilon:.3f}  "
                        f"loss={loss_str}  "
                        f"avg_reward={avg_reward:.2f}"
                    )

            epoch_offset += n_epochs

        # 최종 모델 저장
        self.agent.save(save_path)
        print(f"\n모델 저장 완료: {save_path}")

        return history

    # ── 내부 메서드 ──────────────────────────────

    def _run_epoch(
        self,
        df: pd.DataFrame,
        epsilon: float,
    ) -> tuple[Optional[float], float]:
        """
        한 에포크 실행.

        1. 최대 SAMPLE_SIZE 건 무작위 추출
        2. STEPS_PER_EPOCH 스텝 반복:
             - 샘플에서 랜덤 1건 선택
             - Epsilon-Greedy 행동 선택
             - 보상 계산 (역정규화 금액 사용)
             - ReplayBuffer 저장 → 학습
        """
        # 에포크마다 최대 10,000건 무작위 추출 (레퍼런스 § 5.3 ①)
        sample_df = df.sample(
            n=min(self.cfg.SAMPLE_SIZE, len(df)),
            replace=False,
        ).reset_index(drop=True)

        feature_cols = FeatureNormalizer.FEATURE_NAMES
        features = sample_df[feature_cols].values.astype(np.float32)
        labels = sample_df["label"].values  # 0=정상, 1~4=이상

        total_loss = 0.0
        loss_count = 0
        total_reward = 0.0

        for _ in range(self.cfg.STEPS_PER_EPOCH):
            # 랜덤 샘플 1건 선택
            idx = np.random.randint(len(features))
            state = features[idx]
            is_fraud = bool(labels[idx] > 0)

            # 역정규화: 실제 금액 복원 (보상 계산용, 레퍼런스 § 5.3 ②)
            amount = FeatureNormalizer.denormalize_amount(
                float(state[0])  # amount_normalized = index 0
            )

            # Epsilon-Greedy 행동 선택 (레퍼런스 § 5.3 ③)
            action = self.agent.select_action(state, epsilon)

            # 보상 계산 (레퍼런스 § 5.3 ④)
            reward = self.reward_fn.calculate_reward(action, is_fraud, amount)

            # 1-step MDP: next_state = state, done = True (레퍼런스 § 5.3 ⑤)
            loss = self.agent.step(
                state=state,
                action=action,
                reward=reward,
                next_state=state,
                done=True,
            )

            total_reward += reward
            if loss is not None:
                total_loss += loss
                loss_count += 1

        avg_loss = total_loss / loss_count if loss_count > 0 else None
        avg_reward = total_reward / self.cfg.STEPS_PER_EPOCH

        return avg_loss, avg_reward


# ──────────────────────────────────────────────
# 실행 진입점
# ──────────────────────────────────────────────

if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="리플로우 FDS DQN 학습기")
    parser.add_argument(
        "--model-name",
        type=str,
        default="fds_model.weights.h5",
        help="저장할 모델 파일명 (models/ 하위, 기본값: fds_model.weights.h5)",
    )
    args = parser.parse_args()

    start = time.time()

    _save_path = os.path.join(
        os.path.dirname(__file__), "..", "models", args.model_name
    )

    trainer = DQNTrainer()
    history = trainer.train(save_path=_save_path)

    elapsed = time.time() - start
    print(f"\n총 학습 시간: {elapsed:.1f}초")

    hist_df = pd.DataFrame(history)
    print("\n[Phase별 최종 에포크 요약]")
    last_per_phase = hist_df.groupby("phase").last().reset_index()
    print(
        last_per_phase[["phase", "epsilon", "loss", "avg_reward"]].to_string(
            index=False
        )
    )
