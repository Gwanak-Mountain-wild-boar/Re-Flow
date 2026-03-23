import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle, Clock } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import { useQuery } from '@tanstack/react-query';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import type { CreatePaymentResponse, PaymentStatus } from '@/types/payment';

// ---------------------------------------------------------------------------
// StoreQrPage
// ---------------------------------------------------------------------------
export default function StoreQrPage() {
  const navigate = useNavigate();

  const [amountInput, setAmountInput] = useState('');
  const [paymentData, setPaymentData] = useState<CreatePaymentResponse | null>(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [isExpired, setIsExpired] = useState(false);
  const [isCreating, setIsCreating] = useState(false);

  const amountRFL = Number(amountInput) || 0;

  // ---------------------------------------------------------------------------
  // QR 생성 (서버 호출)
  // ---------------------------------------------------------------------------
  const handleGenerateQr = async () => {
    if (amountRFL <= 0 || isCreating) return;
    setIsCreating(true);
    setPaymentData(null);
    setIsExpired(false);

    try {
      // TODO: 실제 연동 시 Mock 제거
      // const res = await axios.post('/api/payment/create', {
      //   storeId: 'STORE-MOCK-001',
      //   amount: amountRFL,
      // });
      // setPaymentData(res.data);

      // Mock 응답
      const paymentId = `pay_${Date.now()}`;
      const mockData: CreatePaymentResponse = {
        paymentId,
        qrToken: btoa(
          JSON.stringify({
            paymentId,
            storeId: 'STORE-MOCK-001',
            storeName: '청년카페 오늘', // TODO: authStore에서 실제 가맹점명 주입
            amount: amountRFL,
            exp: Math.floor((Date.now() + 120_000) / 1000),
          }),
        ),
        expiredAt: new Date(Date.now() + 120_000).toISOString(),
      };
      setPaymentData(mockData);
      setSecondsLeft(120);
    } catch {
      alert('QR 생성에 실패했습니다. 다시 시도해주세요.');
    } finally {
      setIsCreating(false);
    }
  };

  // ---------------------------------------------------------------------------
  // 120초 카운트다운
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
  }, [paymentData, isExpired]);

  // ---------------------------------------------------------------------------
  // 결제 완료 폴링 (TanStack Query, 1.5초마다)
  // ---------------------------------------------------------------------------
  const { data: statusData } = useQuery({
    queryKey: ['paymentStatus', paymentData?.paymentId],
    queryFn: async (): Promise<PaymentStatus> => {
      // TODO: 실제 연동 시 Mock 제거
      // const res = await axios.get(`/api/payment/status?paymentId=${paymentData!.paymentId}`);
      // return res.data;
      return { status: 'pending' }; // Mock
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
        {/* ---------------------------------------------------------------- */}
        {/* 금액 입력 섹션                                                    */}
        {/* ---------------------------------------------------------------- */}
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

          {amountRFL > 0 && (
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
              → {(amountRFL * 1000).toLocaleString()}원
            </p>
          )}

          <div className="grid grid-cols-4 gap-2">
            {[5, 10, 20, 50].map((amount) => (
              <Button
                key={amount}
                variant={amountRFL === amount ? 'primary' : 'secondary'}
                size="sm"
                fullWidth
                onClick={() => setAmountInput(String(amount))}
              >
                {amount} RFL
              </Button>
            ))}
          </div>

          <Button
            variant="primary"
            size="lg"
            fullWidth
            disabled={amountRFL <= 0 || isCreating}
            onClick={handleGenerateQr}
          >
            {isCreating ? 'QR 생성 중...' : 'QR 생성'}
          </Button>
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* QR 코드 영역                                                      */}
        {/* ---------------------------------------------------------------- */}
        {paymentData && (
          <Card>
            <div className="flex flex-col items-center gap-4">
              {/* QR 이미지 (만료 시 흐리게) */}
              <div
                className="rounded-2xl p-4"
                style={{
                  background: '#ffffff',
                  opacity: isExpired ? 0.3 : 1,
                  transition: 'opacity 0.3s ease',
                }}
              >
                <QRCodeSVG value={paymentData.qrToken} size={200} level="M" />
              </div>

              {/* 금액 */}
              <div className="text-center">
                <p
                  style={{
                    fontSize: 'var(--font-h2)',
                    fontWeight: 'var(--weight-bold)',
                    color: 'var(--foreground)',
                  }}
                >
                  {amountRFL} RFL
                </p>
                <p
                  style={{
                    fontSize: 'var(--font-caption)',
                    color: 'var(--muted-foreground)',
                    marginTop: 4,
                  }}
                >
                  ≈ {(amountRFL * 1000).toLocaleString()}원
                </p>
              </div>

              {/* 상태 표시 */}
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
