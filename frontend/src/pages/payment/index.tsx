import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { MOCK_BENEFICIARY_STATS } from '@/constants/mockData';

// ---------------------------------------------------------------------------
// Mock 데이터 (이 파일에 선언)
// ---------------------------------------------------------------------------
const MOCK_MERCHANT = {
  id: 'MRC-10023',
  name: '청년카페 오늘',
  address: '서울 강남구 테헤란로 123',
};

// ---------------------------------------------------------------------------
// 빠른 금액 선택 목록
// ---------------------------------------------------------------------------
const QUICK_AMOUNTS = [5_000, 10_000, 20_000];

// ---------------------------------------------------------------------------
// PaymentPage
// ---------------------------------------------------------------------------
export default function PaymentPage() {
  const navigate = useNavigate();
  const [amountInput, setAmountInput] = useState('');
  const [showConfirmModal, setShowConfirmModal] = useState(false);
  const [showPinModal, setShowPinModal] = useState(false);
  const [pin, setPin] = useState('');

  const stats = MOCK_BENEFICIARY_STATS;

  // 파생 값
  const amountKRW = Number(amountInput.replace(/,/g, '')) || 0;
  const amountRFL = (amountKRW / 1000).toFixed(3);
  const canPay = amountKRW > 0;

  // 금액 입력 — 숫자만 허용, 천 단위 콤마 자동 적용
  const handleAmountChange = (raw: string) => {
    const digits = raw.replace(/[^0-9]/g, '');
    if (!digits) {
      setAmountInput('');
      return;
    }
    setAmountInput(Number(digits).toLocaleString());
  };

  const handleQuickAmount = (amount: number) => {
    setAmountInput(amount.toLocaleString());
  };

  // 핀 번호 입력 — 6자리 완료 시 자동 결제 처리
  const handlePinChange = (value: string) => {
    const digits = value.replace(/[^0-9]/g, '').slice(0, 6);
    setPin(digits);
    if (digits.length === 6) {
      // Mock: 항상 성공 처리
      navigate('/pay/success');
    }
  };

  return (
    <PageShell>
      <Header title="결제" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-6">
        {/* ---------------------------------------------------------------- */}
        {/* 가맹점 정보 카드                                                  */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <p
            style={{
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            {MOCK_MERCHANT.name}
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 4 }}>
            {MOCK_MERCHANT.address}
          </p>
          <p style={{ fontSize: 'var(--font-micro)', color: 'var(--muted-foreground)', marginTop: 4 }}>
            {MOCK_MERCHANT.id}
          </p>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 현재 잔액 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginBottom: 4 }}>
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
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 금액 입력 섹션                                                    */}
        {/* ---------------------------------------------------------------- */}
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
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
                → {amountRFL} RFL
              </p>
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                (1,000원 = 1 RFL)
              </p>
            </div>
          )}

          {/* 빠른 금액 선택 */}
          <div className="grid grid-cols-3 gap-2">
            {QUICK_AMOUNTS.map((amount) => (
              <Button
                key={amount}
                variant={amountKRW === amount ? 'primary' : 'ghost'}
                size="sm"
                fullWidth
                onClick={() => handleQuickAmount(amount)}
              >
                {amount.toLocaleString()}원
              </Button>
            ))}
          </div>
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* 결제하기 버튼                                                     */}
        {/* ---------------------------------------------------------------- */}
        <Button
          variant="primary"
          size="md"
          fullWidth
          disabled={!canPay}
          onClick={() => setShowConfirmModal(true)}
        >
          {canPay ? `${amountKRW.toLocaleString()}원 결제하기` : '금액을 입력해주세요'}
        </Button>
      </div>

      {/* ------------------------------------------------------------------ */}
      {/* 결제 확인 모달 (중앙 모달 패턴)                                    */}
      {/* ------------------------------------------------------------------ */}
      {showConfirmModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center px-4 bg-black/50"
          onClick={() => setShowConfirmModal(false)}
        >
          <div
            className="w-full max-w-sm p-6"
            style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
                marginBottom: 16,
              }}
            >
              결제 확인
            </p>

            {/* 가맹점 */}
            <div className="flex justify-between">
              <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
                가맹점
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {MOCK_MERCHANT.name}
              </p>
            </div>

            {/* 금액 */}
            <div className="flex justify-between" style={{ marginTop: 8 }}>
              <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
                금액
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {amountRFL} RFL
              </p>
            </div>

            <div style={{ borderTop: '1px solid var(--border)', margin: '16px 0' }} />

            {/* 버튼 2개 */}
            <div className="grid grid-cols-2 gap-3">
              <Button variant="secondary" size="md" fullWidth onClick={() => setShowConfirmModal(false)}>
                취소
              </Button>
              <Button
                variant="primary"
                size="md"
                fullWidth
                onClick={() => {
                  setShowConfirmModal(false);
                  setPin('');
                  setShowPinModal(true);
                }}
              >
                결제 진행
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* ------------------------------------------------------------------ */}
      {/* 핀 번호 입력 모달 (중앙 모달 패턴)                                 */}
      {/* ------------------------------------------------------------------ */}
      {showPinModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center px-4 bg-black/50"
          onClick={() => setShowPinModal(false)}
        >
          <div
            className="w-full max-w-sm p-6"
            style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <p
              className="text-center"
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
                marginBottom: 8,
              }}
            >
              핀 번호 입력
            </p>
            <p
              className="text-center"
              style={{
                fontSize: 'var(--font-caption)',
                color: 'var(--muted-foreground)',
                marginBottom: 20,
              }}
            >
              등록한 6자리 핀 번호를 입력하세요
            </p>

            <input
              className="input-base text-center"
              type="password"
              maxLength={6}
              value={pin}
              onChange={(e) => handlePinChange(e.target.value)}
              autoFocus
              style={{ letterSpacing: '8px', textAlign: 'center' }}
            />
          </div>
        </div>
      )}
    </PageShell>
  );
}
