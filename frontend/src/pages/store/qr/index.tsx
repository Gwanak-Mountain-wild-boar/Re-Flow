import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle, Clock } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import type { QrPayload } from '@/types/payment';

// ---------------------------------------------------------------------------
// StoreQrPage
// ---------------------------------------------------------------------------
export default function StoreQrPage() {
  const navigate = useNavigate();

  const [amountInput, setAmountInput] = useState('');
  const [qrPayload, setQrPayload] = useState<QrPayload | null>(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [isExpired, setIsExpired] = useState(false);
  const [isPaid, setIsPaid] = useState(false);

  const amountRFL = Number(amountInput) || 0;
  const qrValue = qrPayload ? btoa(JSON.stringify(qrPayload)) : '';

  // ---------------------------------------------------------------------------
  // QR 생성
  // ---------------------------------------------------------------------------
  const generateQr = () => {
    if (amountRFL <= 0) return;
    const payload: QrPayload = {
      merchantId: 'STORE-MOCK-001', // TODO: authStore에서 실제 merchantId 주입
      amount: amountRFL,
      expiresAt: Date.now() + 60_000,
    };
    setQrPayload(payload);
    setSecondsLeft(60);
    setIsExpired(false);
    setIsPaid(false);
  };

  // 금액 변경 시 자동 생성
  useEffect(() => {
    if (amountRFL > 0) generateQr();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [amountRFL]);

  // ---------------------------------------------------------------------------
  // 60초 카운트다운
  // ---------------------------------------------------------------------------
  useEffect(() => {
    if (!qrPayload || isPaid) return;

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
  }, [qrPayload, isPaid]);

  // ---------------------------------------------------------------------------
  // 실시간 결제 완료 감지 (Mock — WebSocket/SSE 교체 예정)
  // ---------------------------------------------------------------------------
  useEffect(() => {
    if (!qrPayload || isExpired || isPaid) return;

    // TODO: WebSocket/SSE 연동 시 교체
    // const ws = new WebSocket(`wss://api/payment/status/${merchantId}`);
    // ws.onmessage = (e) => { if (JSON.parse(e.data).success) setIsPaid(true); };
    // return () => ws.close();

    // Mock: 15초 후 자동 완료
    const timer = setTimeout(() => setIsPaid(true), 15_000);
    return () => clearTimeout(timer);
  }, [qrPayload, isExpired, isPaid]);

  // ---------------------------------------------------------------------------
  // 금액 입력 유효성 검사 (양의 정수만)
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
        {/* 금액 입력                                                         */}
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
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
              ≈ {(amountRFL * 1000).toLocaleString()}원
            </p>
          )}
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* QR 코드 영역                                                      */}
        {/* ---------------------------------------------------------------- */}
        {amountRFL > 0 && qrPayload && (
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
                <QRCodeSVG value={qrValue} size={200} level="M" />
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
                  <Button variant="primary" size="md" onClick={generateQr}>
                    QR 재생성
                  </Button>
                </div>
              ) : (
                <div className="flex items-center gap-2">
                  <Clock
                    size={16}
                    style={{
                      color: secondsLeft <= 10 ? 'var(--danger)' : 'var(--muted-foreground)',
                    }}
                  />
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      color: secondsLeft <= 10 ? 'var(--danger)' : 'var(--muted-foreground)',
                      fontWeight:
                        secondsLeft <= 10 ? 'var(--weight-semibold)' : 'var(--weight-normal)',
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
