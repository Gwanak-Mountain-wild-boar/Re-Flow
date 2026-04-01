import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle, Clock } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import { useQuery } from '@tanstack/react-query';
import api from '@/api/axios';
import { useAuthStore } from '@/stores/auth-store';
import { useUserStore } from '@/stores/user-store';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import type { CreatePaymentResponse, PaymentStatusResponse } from '@/types/payment';

// ---------------------------------------------------------------------------
// StoreQrPage
// ---------------------------------------------------------------------------
export default function StoreQrPage() {
  const navigate = useNavigate();

  const userId = useAuthStore((s) => s.userId);
  const storeName = useUserStore((s) => s.user?.name ?? '가맹점');

  const [amountInput, setAmountInput] = useState('');
  const [paymentData, setPaymentData] = useState<CreatePaymentResponse | null>(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [isExpired, setIsExpired] = useState(false);
  const [isCreating, setIsCreating] = useState(false);

  const amountKRW = Number(amountInput) || 0;

  // ---------------------------------------------------------------------------
  // QR 생성 (서버 호출)
  // ---------------------------------------------------------------------------
  const handleGenerateQr = async () => {
    if (amountKRW <= 0 || isCreating) return;
    if (paymentData && !isExpired) return;
    setIsCreating(true);
    setPaymentData(null);
    setIsExpired(false);

    try {
      const res = await api.post<{ status: number; message: string; data: CreatePaymentResponse }>(
        '/api/payments/create',
        { amount: amountKRW },
      );
      const payment = res.data.data;
      setPaymentData(payment);
      const secondsRemaining = Math.floor(
        (new Date(payment.expiredAt).getTime() - Date.now()) / 1000,
      );
      setSecondsLeft(secondsRemaining);
    } catch {
      alert('QR 생성에 실패했습니다. 다시 시도해주세요.');
    } finally {
      setIsCreating(false);
    }
  };

  // ---------------------------------------------------------------------------
  // 카운트다운
  // ---------------------------------------------------------------------------
  useEffect(() => {
    if (!paymentData || isExpired) return;

    const interval = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          clearInterval(interval);
          setIsExpired(true);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(interval);
  }, [paymentData]);

  // ---------------------------------------------------------------------------
  // 결제 완료 폴링 (1.5초마다)
  // ---------------------------------------------------------------------------
  const { data: statusData } = useQuery({
    queryKey: ['paymentStatus', paymentData?.paymentId],
    queryFn: async (): Promise<PaymentStatusResponse> => {
      console.log(paymentData)
      const res = await api.get<{ status: number; message: string; data: PaymentStatusResponse }>(
        
        `/api/payments/status/${paymentData!.paymentId}`,
      );
      return res.data.data;
    },
    enabled: !!paymentData && !isExpired,
    refetchInterval: 1500,
  });

  const isPaid = statusData?.status === 'completed';

  // ---------------------------------------------------------------------------
  // 금액 입력 유효성 검사
  // ---------------------------------------------------------------------------
  const handleAmountChange = (raw: string) => {
    const digits = raw.replace(/[^0-9]/g, '');
    if (!digits) {
      setAmountInput('');
      return;
    }
    const num = Number(digits);
    if (num <= 0) return;
    setAmountInput(String(num));
  };

  // ---------------------------------------------------------------------------
  // 렌더
  // ---------------------------------------------------------------------------
  return (
    <PageShell>
      <Header title="결제 QR 생성" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-6">
        {/* 금액 입력 섹션 */}
        <div className="flex flex-col gap-3">
          <p
            style={{
              fontSize: 'var(--font-body)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            결제 금액
          </p>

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
              RFL
            </span>
          </div>

          {amountKRW > 0 && (
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
              → {(amountKRW * 1000)} 원
              </p>
          )}

          <div className="grid grid-cols-4 gap-2">
            {[1, 3, 5, 10].map((amount) => (
              <Button
                key={amount}
                variant={amountKRW === amount ? 'primary' : 'secondary'}
                size="sm"
                fullWidth
                onClick={() => setAmountInput(String(amount))}
              >
                {amount}RFL
              </Button>
            ))}
          </div>

          <Button
            variant="primary"
            size="lg"
            fullWidth
            disabled={amountKRW <= 0 || isCreating}
            onClick={handleGenerateQr}
          >
            {isCreating ? 'QR 생성 중...' : 'QR 생성'}
          </Button>
        </div>

        {/* QR 코드 영역 */}
        {paymentData && (
          <Card>
            <div className="flex flex-col items-center gap-4">
              <div
                className="rounded-2xl p-4"
                style={{
                  background: '#ffffff',
                  opacity: isExpired ? 0.3 : 1,
                  transition: 'opacity 0.3s ease',
                }}
              >
                <QRCodeSVG
                  value={JSON.stringify({
                    paymentId: paymentData.paymentId,
                    storeUserId: userId,
                    storeName,
                    amount: amountKRW,
                    expiredAt: paymentData.expiredAt,
                  })}
                  size={200}
                  level="M"
                />
              </div>

              <div className="text-center">
                <p
                  style={{
                    fontSize: 'var(--font-h2)',
                    fontWeight: 'var(--weight-bold)',
                    color: 'var(--foreground)',
                  }}
                >
                  {(amountKRW).toFixed(3)} RFL
                </p>
                <p
                  style={{
                    fontSize: 'var(--font-caption)',
                    color: 'var(--muted-foreground)',
                    marginTop: 4,
                  }}
                >
                  ≈ {Math.floor(amountKRW * 1000).toLocaleString()}원
                </p>
              </div>

              {isPaid ? (
                <div className="flex items-center gap-2">
                  <CheckCircle size={20} style={{ color: 'var(--success)' }} />
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--success)',
                    }}
                  >
                    결제가 완료되었습니다
                  </p>
                </div>
              ) : isExpired ? (
                <div className="flex flex-col items-center gap-3">
                  <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>
                    QR이 만료되었습니다
                  </p>
                  <Button
                    variant="primary"
                    size="md"
                    disabled={isCreating}
                    onClick={handleGenerateQr}
                  >
                    QR 재생성
                  </Button>
                </div>
              ) : (
                <div className="flex items-center gap-2">
                  <Clock
                    size={16}
                    style={{
                      color: secondsLeft <= 15 ? 'var(--danger)' : 'var(--muted-foreground)',
                    }}
                  />
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      color: secondsLeft <= 15 ? 'var(--danger)' : 'var(--muted-foreground)',
                      fontWeight:
                        secondsLeft <= 15 ? 'var(--weight-semibold)' : 'var(--weight-normal)',
                    }}
                  >
                    {secondsLeft}초 후 만료
                  </p>
                </div>
              )}

              {!isPaid && !isExpired && (
                <p
                  className="text-center"
                  style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}
                >
                  수혜자가 QR을 스캔하면 결제가 진행됩니다
                </p>
              )}
            </div>
          </Card>
        )}
      </div>
    </PageShell>
  );
}
