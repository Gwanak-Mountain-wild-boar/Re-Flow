"""
리플로우 FDS DQN 모델
설계 기준: 레퍼런스 FDS 상세 분석 보고서 § 3, Reward_Design_v3

신경망 구조: 17 → 64 → 32 → 16 → 3
기존 레퍼런스와 동일한 구조를 유지하며, 입력 차원만 리플로우 17개 특징으로 대응합니다.
"""

import os
import random
from collections import deque

import numpy as np
from tensorflow import keras

from reward_function import Action, RewardFunction


# ──────────────────────────────────────────────
# 신경망 빌더
# ──────────────────────────────────────────────


def build_dqn_network(input_dim: int = 17, output_dim: int = 3) -> keras.Model:
    """
    레퍼런스 § 3.1 구조 그대로 적용:
        입력  [ 17 ]
        은닉1 [ 64 ]  Dense + ReLU + BatchNorm + Dropout(0.2)
        은닉2 [ 32 ]  Dense + ReLU + BatchNorm + Dropout(0.2)
        은닉3 [ 16 ]  Dense + ReLU  (Dropout 없음)
        출력  [  3 ]  Dense + Linear  (Q값)

    가중치 초기화: He Normal (은닉층), Glorot Uniform (출력층)
    손실 함수   : Huber Loss (delta=1.0)
    옵티마이저  : Adam (lr=0.001, clipnorm=1.0)
    """
    inputs = keras.Input(shape=(input_dim,), name="state_input")

    # 은닉층 1
    x = keras.layers.Dense(
        64,
        activation="relu",
        kernel_initializer="he_normal",
        name="hidden_1",
    )(inputs)
    x = keras.layers.BatchNormalization(name="bn_1")(x)
    x = keras.layers.Dropout(0.2, name="dropout_1")(x)

    # 은닉층 2
    x = keras.layers.Dense(
        32,
        activation="relu",
        kernel_initializer="he_normal",
        name="hidden_2",
    )(x)
    x = keras.layers.BatchNormalization(name="bn_2")(x)
    x = keras.layers.Dropout(0.2, name="dropout_2")(x)

    # 은닉층 3 (Dropout 없음)
    x = keras.layers.Dense(
        16,
        activation="relu",
        kernel_initializer="he_normal",
        name="hidden_3",
    )(x)

    # 출력층: Q값 (linear)
    outputs = keras.layers.Dense(
        output_dim,
        activation="linear",
        kernel_initializer="glorot_uniform",
        name="q_values",
    )(x)

    model = keras.Model(inputs=inputs, outputs=outputs, name="reflow_dqn")
    model.compile(
        optimizer=keras.optimizers.Adam(learning_rate=0.001, clipnorm=1.0),
        loss=keras.losses.Huber(delta=1.0),
    )
    return model


# ──────────────────────────────────────────────
# Experience Replay Buffer
# ──────────────────────────────────────────────


class ReplayBuffer:
    """
    (state, action, reward, next_state, done) 경험을 저장하는 원형 버퍼.
    레퍼런스 최종 설정값: 10,000 (MODEL_METADATA 기준)
    """

    def __init__(self, maxlen: int = 10_000):
        self._buffer = deque(maxlen=maxlen)

    def push(
        self,
        state: np.ndarray,
        action: int,
        reward: float,
        next_state: np.ndarray,
        done: bool,
    ) -> None:
        self._buffer.append((state, action, reward, next_state, float(done)))

    def sample(self, batch_size: int) -> tuple:
        """배치 샘플링 후 numpy 배열로 반환"""
        batch = random.sample(self._buffer, batch_size)
        states, actions, rewards, next_states, dones = zip(*batch)
        return (
            np.array(states, dtype=np.float32),
            np.array(actions, dtype=np.int32),
            np.array(rewards, dtype=np.float32),
            np.array(next_states, dtype=np.float32),
            np.array(dones, dtype=np.float32),
        )

    def __len__(self) -> int:
        return len(self._buffer)


# ──────────────────────────────────────────────
# DQN 에이전트
# ──────────────────────────────────────────────


class DQNAgent:
    """
    Main Network + Target Network 구조.
    레퍼런스 § 3.2: 100 스텝마다 Target Network Hard update.

    행동 선택: Epsilon-Greedy (§ 3.3)
        epsilon > random → 무작위 탐험
        else             → argmax Q값 활용
    """

    N_ACTIONS = len(Action)

    def __init__(
        self,
        input_dim: int = 17,
        gamma: float = 0.99,  # 할인율
        target_update_freq: int = 100,  # Target Network 업데이트 주기 (스텝)
        buffer_size: int = 10_000,
        batch_size: int = 64,
    ):
        self.input_dim = input_dim
        self.gamma = gamma
        self.target_update_freq = target_update_freq
        self.batch_size = batch_size

        # Main / Target Network
        self.main_network = build_dqn_network(input_dim, self.N_ACTIONS)
        self.target_network = build_dqn_network(input_dim, self.N_ACTIONS)
        self._sync_target()

        self.replay_buffer = ReplayBuffer(maxlen=buffer_size)
        self.reward_fn = RewardFunction()

        self._step_count = 0  # Target Network 업데이트 카운터

    # ── 행동 선택 ─────────────────────────────────

    def select_action(self, state: np.ndarray, epsilon: float) -> int:
        """Epsilon-Greedy 행동 선택"""
        if random.random() < epsilon:
            return random.randint(0, self.N_ACTIONS - 1)
        q_values = self._predict_q(state)
        return int(np.argmax(q_values))

    def get_q_values(self, state: np.ndarray) -> np.ndarray:
        """추론 전용: 단일 상태의 Q값 반환 (epsilon 없음)"""
        return self._predict_q(state)

    # ── 학습 ─────────────────────────────────────

    def step(
        self,
        state: np.ndarray,
        action: int,
        reward: float,
        next_state: np.ndarray,
        done: bool = True,  # 1-step MDP이므로 항상 True
    ) -> float | None:
        """
        경험 저장 → 배치 학습 → Target Network 업데이트.
        Returns loss (버퍼 미달 시 None).
        """
        self.replay_buffer.push(state, action, reward, next_state, done)
        self._step_count += 1

        loss = None
        if len(self.replay_buffer) >= self.batch_size:
            loss = self._train_step()

        # 100 스텝마다 Target Network Hard update
        if self._step_count % self.target_update_freq == 0:
            self._sync_target()

        return loss

    # ── 모델 저장 / 로드 ──────────────────────────

    def save(self, path: str) -> None:
        """Main Network 가중치 저장"""
        os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
        self.main_network.save_weights(path)

    def load(self, path: str) -> None:
        """Main Network 가중치 로드 후 Target Network 동기화"""
        self.main_network.load_weights(path)
        self._sync_target()

    # ── 내부 메서드 ──────────────────────────────

    def _train_step(self) -> float:
        """
        Replay Buffer에서 배치 샘플링 → Bellman 타깃 계산 → Main Network 업데이트.

        1-step MDP (done=1 고정) 이므로:
            target = reward  (done=1이면 미래 Q값이 0)
        """
        states, actions, rewards, next_states, dones = self.replay_buffer.sample(
            self.batch_size
        )

        # Target Network로 다음 상태 Q값 계산
        next_q = self.target_network(next_states, training=False).numpy()
        max_next_q = np.max(next_q, axis=1)

        # Bellman 타깃: done=1이면 미래 항 소멸
        targets_full = self.main_network(states, training=False).numpy()
        for i, (a, r, d, nq) in enumerate(zip(actions, rewards, dones, max_next_q)):
            targets_full[i][a] = r + self.gamma * nq * (1.0 - d)

        # Huber Loss로 Main Network 업데이트
        history = self.main_network.fit(
            states,
            targets_full,
            batch_size=self.batch_size,
            epochs=1,
            verbose=0,
        )
        return float(history.history["loss"][0])

    def _sync_target(self) -> None:
        """Target Network ← Main Network 가중치 복사 (Hard update)"""
        self.target_network.set_weights(self.main_network.get_weights())

    def _predict_q(self, state: np.ndarray) -> np.ndarray:
        """단일 상태 Q값 예측 (배치 차원 자동 처리)"""
        s = state.reshape(1, -1).astype(np.float32)
        return self.main_network(s, training=False).numpy()[0]
