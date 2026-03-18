import { useState } from 'react';
import { X } from 'lucide-react';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { MOCK_DONOR_STATS } from '@/constants/mockData';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type TabType = 'charge' | 'refund';

// ---------------------------------------------------------------------------
// 빠른 선택 금액
// ---------------------------------------------------------------------------
const QUICK_AMOUNTS = [10_000, 30_000, 50_000];

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface BalanceModalProps {
  onClose: () => void;
}

// ---------------------------------------------------------------------------
// BalanceModal
// ---------------------------------------------------------------------------
export function BalanceModal({ onClose }: BalanceModalProps) {
  const [activeTab, setActiveTab] = useState<TabType>('charge');
  const [amountInput, setAmountInput] = useState('');

  const stats = MOCK_DONOR_STATS;

  // 파생 값
  const amountKRW = Number(amountInput.replace(/,/g, '')) || 0;
  const amountRFL = (amountKRW / 1000).toFixed(3);
  const canSubmit = amountKRW > 0;
  const maxRefundKRW = stats.balanceRFL * 1000;

  // 탭 전환 시 금액 초기화
  const handleTabChange = (tab: TabType) => {
    setActiveTab(tab);
    setAmountInput('');
  };

  // 금액 입력 — 숫자만 허용, 천 단위 콤마 자동 적용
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
    setAmountInput(num.toLocaleString());
  };

  const handleQuickAmount = (amount: number) => {
    let num = amount;
    if (activeTab === 'refund' && num > maxRefundKRW) {
      num = maxRefundKRW;
    }
    setAmountInput(num.toLocaleString());
  };

  // CTA 실행 (Mock)
  const handleSubmit = () => {
    if (activeTab === 'charge') {
      alert('충전이 완료되었습니다!');
    } else {
      alert('환불 신청이 완료되었습니다!');
    }
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end bg-black/50"
      onClick={onClose}
    >
      <div
        className="w-full max-h-[85vh] overflow-y-auto scrollbar-hide"
        style={{
          background: 'var(--card)',
          borderRadius: 'var(--radius-xl) var(--radius-xl) 0 0',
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
          className="flex"
          style={{ borderBottom: '1px solid var(--border)' }}
        >
          {(['charge', 'refund'] as TabType[]).map((tab) => {
            const isActive = activeTab === tab;
            return (
              <button
                key={tab}
                type="button"
                className="flex-1 py-3"
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: isActive ? 'var(--weight-semibold)' : 'var(--weight-normal)',
                  color: isActive ? 'var(--primary)' : 'var(--muted-foreground)',
                  borderBottom: isActive ? '2px solid var(--primary)' : '2px solid transparent',
                  marginBottom: -1,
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
              {stats.balanceRFL.toFixed(3)} RFL
            </p>
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 2 }}>
              ≈ {(stats.balanceRFL * 1000).toLocaleString()}원
            </p>
          </Card>

          {/* -------------------------------------------------------------- */}
          {/* 환불 탭 전용: 환불 가능 금액 카드                               */}
          {/* -------------------------------------------------------------- */}
          {activeTab === 'refund' && (
            <Card>
              <p
                style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginBottom: 4 }}
              >
                환불 가능 금액
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {stats.balanceRFL.toFixed(3)} RFL
              </p>
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 2 }}>
                {(stats.balanceRFL * 1000).toLocaleString()}원
              </p>
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 8 }}>
                발행 완료 상태의 미사용 RFL만 환불 가능합니다
              </p>
            </Card>
          )}

          {/* -------------------------------------------------------------- */}
          {/* 금액 입력 섹션                                                  */}
          {/* -------------------------------------------------------------- */}
          <div className="flex flex-col gap-3">
            {/* 금액 입력 필드 */}
            <div className="relative">
              <input
                className="input-base"
                type="text"
                inputMode="numeric"
                placeholder="0"
                value={amountInput}
                onChange={(e) => handleAmountChange(e.target.value)}
                style={{ paddingRight: 40 }}
              />
              <span
                className="absolute right-4 top-1/2 -translate-y-1/2"
                style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
              >
                원
              </span>
            </div>

            {/* RFL 환산 (금액 > 0일 때만 표시) */}
            {amountKRW > 0 && (
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
                {activeTab === 'charge'
                  ? `→ ${amountRFL} RFL 발급 예정`
                  : `→ ${amountRFL} RFL 환불`}
              </p>
            )}

            {/* 빠른 선택 버튼 */}
            <div className="grid grid-cols-3 gap-2">
              {QUICK_AMOUNTS.map((amount) => (
                <Button
                  key={amount}
                  variant={amountKRW === amount ? 'primary' : 'ghost'}
                  size="sm"
                  fullWidth
                  onClick={() => handleQuickAmount(amount)}
                >
                  {(amount / 10_000).toLocaleString()}만원
                </Button>
              ))}
            </div>
          </div>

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
            size="md"
            fullWidth
            disabled={!canSubmit}
            onClick={handleSubmit}
          >
            {canSubmit
              ? activeTab === 'charge'
                ? `${amountKRW.toLocaleString()}원 충전하기`
                : `${amountKRW.toLocaleString()}원 환불 신청`
              : '금액을 입력해주세요'}
          </Button>
        </div>
      </div>
    </div>
  );
}
