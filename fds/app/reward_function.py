"""
리플로우 FDS 보상 함수
설계 기준: Reward_Design_v3

모든 이상 거래는 수혜자-가맹점 공모를 전제로 합니다.
오탐 발생 시 정상 가맹점의 정산이 제외되므로, 기존 ref. 대비 오탐 패널티를 높게 설정합니다.
"""

import math
from enum import IntEnum


class Action(IntEnum):
    APPROVE       = 0  # 정산 금액에 포함
    MANUAL_REVIEW = 1  # 정산 제외 후 운영자 검토 대기
    BLOCK         = 2  # 정산 제외 확정


class RewardFunction:
    """
    Reward_Design_v3 § 2 보상 매트릭스 구현.

    기본 매트릭스 (정상 / 이상):
        APPROVE       : +10.0  / -1,000.0
        MANUAL_REVIEW : -10.0  / +50.0
        BLOCK         : -50.0  / +200.0

    이상 거래에는 금액 가중치를 추가 적용합니다.
        weight = 1 + log10(amount + 1) / 5
    """

    # ── 기본 보상 매트릭스 ──────────────────────────
    _BASE_REWARDS = {
        #                      정상     이상(공모)
        Action.APPROVE:       (+10.0, -1_000.0),
        Action.MANUAL_REVIEW: (-10.0,    +50.0),
        Action.BLOCK:         (-50.0,   +200.0),
    }

    def calculate_reward(
        self,
        action: int,
        is_fraud: bool,
        amount: float = 0.0,
    ) -> float:
        """
        보상값 계산.

        Parameters
        ----------
        action   : 모델이 선택한 행동 (Action 정수값)
        is_fraud : 실제 이상 거래 여부
        amount   : 역정규화된 실제 결제 금액 (원). 이상 거래 가중치 계산에 사용.

        Returns
        -------
        float : 최종 보상값
        """
        action = Action(action)
        idx = 1 if is_fraud else 0
        base = self._BASE_REWARDS[action][idx]

        # 이상 거래에만 금액 가중치 적용 (Reward_Design_v3 § 2.2)
        if is_fraud:
            weight = 1.0 + math.log10(amount + 1) / 5.0
            return base * weight

        return base

    def reward_matrix_summary(self) -> dict:
        """보상 매트릭스 전체 수치 반환 (디버깅/로깅용)"""
        return {
            action.name: {
                "normal": self._BASE_REWARDS[action][0],
                "fraud":  self._BASE_REWARDS[action][1],
            }
            for action in Action
        }
