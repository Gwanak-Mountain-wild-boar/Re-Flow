import { useState } from 'react';
import { X } from 'lucide-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { postCharge } from '@/api/charge';
import { postRefund } from '@/api/refund';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type TabType = 'charge' | 'refund';

// ---------------------------------------------------------------------------
// 충전 탭 빠른 선택 금액 (RFL)
// ---------------------------------------------------------------------------
const CHARGE_QUICK_AMOUNTS = [10, 30, 50, 100];

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface BalanceModalProps {
  onClose: () => void;
  balanceRFL: number;
  balanceKRW: number;
}

// ---------------------------------------------------------------------------
// BalanceModal
// ---------------------------------------------------------------------------
export function BalanceModal({ onClose, balanceRFL, balanceKRW }: BalanceModalProps) {
  const [activeTab, setActiveTab] = useState<TabType>('charge');
  const [amountInput, setAmountInput] = useState('');
  const [pinCode, setPinCode] = useState('');
  const queryClient = useQueryClient();

  // 파생 값
  const rawValue = Number(amountInput.replace(/,/g, '')) || 0;
  // 충전 탭: RFL 입력 → 원화 환산
  const chargeRFL = activeTab === 'charge' ? rawValue : 0;
  const chargeKRW = chargeRFL * 1000;
  // 환불 탭: 원화 입력 → RFL 환산
  const refundKRW = activeTab === 'refund' ? rawValue : 0;
  const refundRFL = (refundKRW / 1000).toFixed(3);
  const refundTokenAmount = refundKRW / 1000;
  const maxRefundKRW = balanceKRW;

  const canSubmit = rawValue > 0;

  // 탭 전환 시 금액 초기화
  const handleTabChange = (tab: TabType) => {
    setActiveTab(tab);
    setAmountInput('');
    setPinCode('');
  };

  // 금액 입력 핸들러
  const handleAmountChange = (raw: string) => {
    const digits = raw.replace(/[^0-9]/g, '');
    if (!digits) {
      setAmountInput('');
      return;
    }
    let num = Number(digits);
    // 환불 탭: 잔액 초과 시 잔액으로 자동 보정
    if (activeTab === 'refund' && num > maxRefundKRW) {
      num = maxRefundKRW;
    }
    // 충전 탭은 숫자 그대로 (RFL이므로 콤마 불필요하지만 일관성 유지)
    setAmountInput(activeTab === 'charge' ? String(num) : num.toLocaleString());
  };

  const handleChargeQuick = (amount: number) => {
    setAmountInput(String(amount));
  };

  const chargeMutation = useMutation({
    mutationFn: (amount: number) => postCharge(amount),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['walletBalance'] });
      alert(`충전 완료\ntxHash: ${data.txHash}`);
      onClose();
    },
    onError: (err: unknown) => {
      const code = (err as any)?.response?.data?.errorCode ?? 'UNKNOWN';
      const messages: Record<string, string> = {
        WALLET_NOT_FOUND: '지갑을 찾을 수 없습니다.',
        BLOCKCHAIN_TX_FAILED: '블록체인 처리 중 오류가 발생했습니다. 다시 시도해주세요.',
        IDEMPOTENCY_CONFLICT: '이미 처리된 요청입니다.',
      };
      alert(messages[code] ?? '충전에 실패했습니다. 다시 시도해주세요.');
    },
  });

  const refundMutation = useMutation({
    mutationFn: ({ amount, pin }: { amount: number; pin: string }) => postRefund(amount, pin),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['walletBalance'] });
      alert(
        `환불 신청 완료\n환불 금액: ${data.data.refundCashAmount.toLocaleString()}원\ntxHash: ${data.data.onchainTxHash}`,
      );
      onClose();
    },
    onError: (err: unknown) => {
      const message: string =
        (err as any)?.response?.data?.message ?? '환불 처리 중 오류가 발생했습니다.';
      if (message.includes('핀번호가 일치하지 않습니다')) {
        alert('핀번호가 일치하지 않습니다. 다시 입력해주세요.');
        setPinCode('');
        return;
      }
      alert(message);
    },
  });

  const handleSubmit = () => {
    if (activeTab === 'charge') {
      chargeMutation.mutate(chargeRFL * 1000); // RFL → KRW
    } else {
      if (refundTokenAmount <= 0) return;
      if (!Number.isInteger(refundTokenAmount)) {
        alert('환불은 정수 토큰 단위만 가능합니다.');
        return;
      }
      if (pinCode.length !== 6) {
        alert('PIN 번호 6자리를 입력해주세요.');
        return;
      }
      refundMutation.mutate({ amount: refundTokenAmount, pin: pinCode });
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/85"
      onClick={onClose}
    >
      <div
        className="w-full max-w-[430px] max-h-[85vh] overflow-y-auto scrollbar-hide"
        style={{
          background: 'var(--color-background-primary, #ffffff)',
          borderRadius: '20px 20px 0 0',
          paddingBottom: 'env(safe-area-inset-bottom)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* 핸들 */}
        <div className="flex justify-center pb-2 pt-3">
          <div style={{ width: 36, height: 4, borderRadius: 2, background: 'var(--border)' }} />
        </div>

        {/* 헤더 */}
        <div
          className="sticky top-0 flex items-center justify-between px-4 py-4"
          style={{ background: 'var(--card)', borderBottom: '1px solid var(--border)' }}
        >
          <span
            style={{
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            잔액 환불&amp;충전
          </span>
          <button type="button" onClick={onClose} aria-label="닫기">
            <X size={20} style={{ color: 'var(--muted-foreground)' }} />
          </button>
        </div>

        {/* 탭 */}
        <div
          className="flex gap-1 p-2"
          style={{ borderBottom: '1px solid var(--border)' }}
        >
          {(['charge', 'refund'] as TabType[]).map((tab) => {
            const isActive = activeTab === tab;
            return (
              <button
                key={tab}
                type="button"
                className="flex-1 h-14"
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: isActive ? 'var(--weight-semibold)' : 'var(--weight-normal)',
                  color: isActive ? '#ffffff' : 'var(--muted-foreground)',
                  background: isActive ? 'var(--primary)' : 'transparent',
                  borderRadius: 'var(--radius-md)',
                  transition: 'background 0.15s ease, color 0.15s ease',
                }}
                onClick={() => handleTabChange(tab)}
              >
                {tab === 'charge' ? '충전' : '환불'}
              </button>
            );
          })}
        </div>

        {/* 콘텐츠 */}
        <div className="flex flex-col gap-5 p-4">
          {/* -------------------------------------------------------------- */}
          {/* 현재 잔액 카드 (두 탭 공통)                                     */}
          {/* -------------------------------------------------------------- */}
          <Card>
            <p
              style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginBottom: 4 }}
            >
              현재 잔액
            </p>
            <p
              style={{
                fontSize: 'var(--font-h2)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
              }}
            >
              {balanceRFL.toFixed(3)} RFL
            </p>
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 2 }}>
              ≈ {balanceKRW.toLocaleString()}원
            </p>
          </Card>

          {/* -------------------------------------------------------------- */}
          {/* 금액 입력 섹션                                                  */}
          {/* -------------------------------------------------------------- */}
          <div className="flex flex-col gap-3">
            <p
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              {activeTab === 'charge' ? '충전 금액' : '환불 금액'}
            </p>
            {/* 금액 입력 필드 */}
            <div className="relative">
              <input
                className="input-base"
                type="text"
                inputMode="numeric"
                placeholder="0"
                value={amountInput}
                onChange={(e) => handleAmountChange(e.target.value)}
                style={{ paddingRight: 48 }}
              />
              <span
                className="absolute right-4 top-1/2 -translate-y-1/2"
                style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
              >
                {activeTab === 'charge' ? 'RFL' : '원'}
              </span>
            </div>

            {/* 환산 힌트 (금액 > 0일 때만 표시) */}
            {rawValue > 0 && (
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
                {activeTab === 'charge'
                  ? `→ ${chargeKRW.toLocaleString()}원 충전`
                  : `→ ${refundRFL} RFL 환불`}
              </p>
            )}

            {/* 충전 탭: 빠른 선택 버튼 */}
            {activeTab === 'charge' && (
              <div className="grid grid-cols-4 gap-2">
                {CHARGE_QUICK_AMOUNTS.map((amount) => (
                  <Button
                    key={amount}
                    variant={chargeRFL === amount ? 'primary' : 'secondary'}
                    size="sm"
                    fullWidth
                    onClick={() => handleChargeQuick(amount)}
                  >
                    {amount} RFL
                  </Button>
                ))}
              </div>
            )}
          </div>

          {/* -------------------------------------------------------------- */}
          {/* 환불 탭: PIN 번호 입력                                          */}
          {/* -------------------------------------------------------------- */}
          {activeTab === 'refund' && (
            <div className="flex flex-col gap-3">
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                PIN 번호
              </p>
              <input
                className="input-base text-center"
                type="password"
                inputMode="numeric"
                maxLength={6}
                placeholder="6자리 PIN 번호"
                value={pinCode}
                onChange={(e) => setPinCode(e.target.value.replace(/[^0-9]/g, ''))}
                style={{ letterSpacing: '0.4em' }}
              />
            </div>
          )}

          {/* -------------------------------------------------------------- */}
          {/* 안내 문구                                                        */}
          {/* -------------------------------------------------------------- */}
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {activeTab === 'charge'
              ? '충전 금액만큼 결제가 진행되며, 동일 금액의 기부 토큰이 즉시 발급됩니다.'
              : '사용 중이거나 정산 완료된 기부금은 환불되지 않습니다.'}
          </p>

          {/* -------------------------------------------------------------- */}
          {/* CTA 버튼                                                         */}
          {/* -------------------------------------------------------------- */}
          <Button
            variant={activeTab === 'charge' ? 'primary' : 'danger'}
            size="lg"
            fullWidth
            disabled={
              !canSubmit ||
              chargeMutation.isPending ||
              refundMutation.isPending ||
              (activeTab === 'refund' && pinCode.length !== 6)
            }
            onClick={handleSubmit}
          >
            {chargeMutation.isPending || refundMutation.isPending
              ? '처리 중...'
              : canSubmit
                ? activeTab === 'charge'
                  ? '충전하기'
                  : '환불 신청'
                : '금액을 입력해주세요'}
          </Button>
        </div>
      </div>
    </div>
  );
}
