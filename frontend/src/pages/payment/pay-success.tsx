import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Card from '@/components/card';
import Button from '@/components/button/button';

// ---------------------------------------------------------------------------
// Mock 데이터 (이 파일에 선언)
// ---------------------------------------------------------------------------
const MOCK_PAYMENT_RESULT = {
  merchant: '청년카페 오늘',
  amountRFL: '9.500 RFL',
  amountKRW: '9,500원',
  date: '2026-03-12 18:05',
  txHash: '0x9ab3...12de',
};

// ---------------------------------------------------------------------------
// PaySuccessPage
// ---------------------------------------------------------------------------
export default function PaySuccessPage() {
  const navigate = useNavigate();
  const [countdown, setCountdown] = useState(3);
  const [showTx, setShowTx] = useState(false);

  const paymentData = MOCK_PAYMENT_RESULT;

  // 3초 카운트다운 후 자동 이동
  useEffect(() => {
    const timer = setInterval(() => {
      setCountdown((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          navigate('/app?role=beneficiary');
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [navigate]);

  const infoRows = [
    { label: '가맹점', value: paymentData.merchant },
    { label: '결제 일시', value: paymentData.date },
  ];

  return (
    <PageShell>
      <div className="page-content flex flex-col items-center">
        {/* 성공 아이콘 */}
        <div
          style={{
            background: 'var(--success-bg)',
            borderRadius: '50%',
            padding: 20,
            marginTop: 32,
          }}
        >
          <CheckCircle size={64} style={{ color: 'var(--success)' }} />
        </div>

        {/* 결제 완료 텍스트 */}
        <p
          style={{
            fontSize: 'var(--font-h2)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
            marginTop: 16,
          }}
        >
          결제 완료
        </p>

        {/* 결제 금액 */}
        <p
          style={{
            fontSize: 'var(--font-amount-large)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--primary)',
            marginTop: 8,
          }}
        >
          {paymentData.amountRFL}
        </p>

        {/* 원화 환산 */}
        <p
          style={{
            fontSize: 'var(--font-h3)',
            color: 'var(--muted-foreground)',
            marginTop: 4,
          }}
        >
          {paymentData.amountKRW}
        </p>

        {/* 결제 정보 카드 */}
        <Card className="w-full mt-6">
          {infoRows.map((row, idx) => (
            <div
              key={row.label}
              className="flex justify-between py-3"
              style={
                idx < infoRows.length - 1
                  ? { borderBottom: '1px solid var(--border)' }
                  : undefined
              }
            >
              <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                {row.label}
              </span>
              <span
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {row.value}
              </span>
            </div>
          ))}
        </Card>

        {/* 검증 정보 토글 카드 */}
        <Card className="w-full mt-3">
          <button
            type="button"
            className="flex w-full items-center justify-between"
            onClick={() => setShowTx((prev) => !prev)}
          >
            <span
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              검증 정보 보기
            </span>
            <span style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
              {showTx ? '접기' : '펼치기'}
            </span>
          </button>

          {showTx && (
            <div
              className="mt-3 pt-3"
              style={{ borderTop: '1px solid var(--border)' }}
            >
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                txHash
              </p>
              <p
                style={{
                  fontFamily: 'monospace',
                  fontSize: 'var(--font-caption)',
                  color: 'var(--foreground)',
                  wordBreak: 'break-all',
                  marginTop: 4,
                }}
              >
                {paymentData.txHash}
              </p>
              <p
                style={{
                  fontSize: 'var(--font-caption)',
                  color: 'var(--muted-foreground)',
                  marginTop: 8,
                }}
              >
                {paymentData.date} (KST)
              </p>
            </div>
          )}
        </Card>

        {/* 홈으로 이동 버튼 (카운트다운) */}
        <Button
          variant="primary"
          size="md"
          fullWidth
          className="mt-6"
          onClick={() => navigate('/app?role=beneficiary')}
        >
          홈으로 이동 ({countdown}초)
        </Button>
      </div>
    </PageShell>
  );
}
