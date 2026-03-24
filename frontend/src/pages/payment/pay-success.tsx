import { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { CheckCircle } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { TxHashViewer } from '@/components/tx-hash-viewer';
import { ROUTES } from '@/constants/routes';

// ---------------------------------------------------------------------------
// PaySuccessPage
// ---------------------------------------------------------------------------
export default function PaySuccessPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [countdown, setCountdown] = useState(3);

  // navigate('/pay/success', { state: { txHash, amount } }) 로 전달받음
  const { txHash, amount, storeName } = (location.state ?? {}) as {
    txHash?: string;
    amount?: number; // KRW
    storeName?: string;
  };

  const amountRFL = amount ? (amount / 1000).toFixed(3) : '-';
  const amountKRW = amount ? amount.toLocaleString() : '-';

  // 3초 카운트다운 후 자동 이동
  useEffect(() => {
    const timer = setInterval(() => {
      setCountdown((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          navigate(ROUTES.BENEFICIARY_HOME, { replace: true });
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [navigate]);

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
          {amountRFL} RFL
        </p>

        {/* 원화 환산 */}
        <p
          style={{
            fontSize: 'var(--font-h3)',
            color: 'var(--muted-foreground)',
            marginTop: 4,
          }}
        >
          {amountKRW}원
        </p>

        {/* 결제 정보 카드 */}
        <Card className="mt-6 w-full">
          {storeName && (
            <div
              className="flex justify-between py-3"
              style={{ borderBottom: '1px solid var(--border)' }}
            >
              <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                가맹점
              </span>
              <span
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {storeName}
              </span>
            </div>
          )}
          <div className="flex justify-between py-3">
            <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
              결제 금액
            </span>
            <span
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              {amountRFL} RFL
            </span>
          </div>
        </Card>

        {/* txHash 검증 카드 */}
        {txHash && (
          <div className="mt-3 w-full">
            <TxHashViewer txHash={txHash} />
          </div>
        )}

        {/* 홈으로 이동 버튼 (카운트다운) */}
        <Button
          variant="primary"
          size="md"
          fullWidth
          className="mt-6"
          onClick={() => navigate(ROUTES.BENEFICIARY_HOME, { replace: true })}
        >
          홈으로 이동 ({countdown}초)
        </Button>
      </div>
    </PageShell>
  );
}
