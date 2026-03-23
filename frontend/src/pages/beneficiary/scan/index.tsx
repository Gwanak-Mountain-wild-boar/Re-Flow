import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { CameraOff, AlertCircle } from 'lucide-react';
import jsQR from 'jsqr';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Button from '@/components/button/button';
import type { PaymentErrorType } from '@/types/payment';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type PermissionState = 'checking' | 'granted' | 'denied';

// ---------------------------------------------------------------------------
// BeneficiaryScanPage
// ---------------------------------------------------------------------------
export default function BeneficiaryScanPage() {
  const navigate = useNavigate();

  const [permission, setPermission] = useState<PermissionState>('checking');
  const [scannedToken, setScannedToken] = useState<string | null>(null);
  const [scannedMeta, setScannedMeta] = useState<{ storeName: string; amount: number } | null>(
    null,
  );
  const [showConfirmModal, setShowConfirmModal] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [scanError, setScanError] = useState('');

  const videoRef = useRef<HTMLVideoElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const animFrameRef = useRef<number>(0);
  const isScanningRef = useRef(false);
  const streamRef = useRef<MediaStream | null>(null);

  // ---------------------------------------------------------------------------
  // 카메라 시작 (권한 확인 포함)
  // ---------------------------------------------------------------------------
  useEffect(() => {
    const startCamera = async () => {
      try {
        // Android Chrome 후면 카메라 우선 요청
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { exact: 'environment' } },
        });
        streamRef.current = stream;
        setPermission('granted');
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          videoRef.current.onloadedmetadata = () => scanLoop();
        }
      } catch (err) {
        if ((err as Error).name === 'NotAllowedError') {
          setPermission('denied');
        } else {
          // 후면 카메라 강제 실패 시 기본 카메라로 재시도
          try {
            const stream = await navigator.mediaDevices.getUserMedia({ video: true });
            streamRef.current = stream;
            setPermission('granted');
            if (videoRef.current) {
              videoRef.current.srcObject = stream;
              videoRef.current.onloadedmetadata = () => scanLoop();
            }
          } catch {
            setPermission('denied');
          }
        }
      }
    };

    startCamera();

    return () => {
      cancelAnimationFrame(animFrameRef.current);
      streamRef.current?.getTracks().forEach((t) => t.stop());
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // ---------------------------------------------------------------------------
  // QR 스캔 루프 (중복 감지 방지)
  // ---------------------------------------------------------------------------
  const scanLoop = () => {
    const video = videoRef.current;
    const canvas = canvasRef.current;

    if (!video || !canvas || video.readyState !== video.HAVE_ENOUGH_DATA) {
      animFrameRef.current = requestAnimationFrame(scanLoop);
      return;
    }

    if (isScanningRef.current) return;

    // willReadFrequently: true — Canvas2D readback 경고 방지
    const ctx = canvas.getContext('2d', { willReadFrequently: true })!;
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    ctx.drawImage(video, 0, 0);

    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const code = jsQR(imageData.data, canvas.width, canvas.height);

    if (code) {
      isScanningRef.current = true;
      cancelAnimationFrame(animFrameRef.current);
      handleQrDetected(code.data);
      return;
    }

    animFrameRef.current = requestAnimationFrame(scanLoop);
  };

  // ---------------------------------------------------------------------------
  // QR 디코딩 (JWT payload 파싱 — 서명 검증은 서버에서 처리)
  // ---------------------------------------------------------------------------
  const handleQrDetected = (raw: string) => {
    try {
      const parts = raw.split('.');
      if (parts.length !== 3) throw new Error('invalid_jwt');

      // Base64url → Base64 변환 후 디코딩
      const payload = JSON.parse(
        atob(parts[1].replace(/-/g, '+').replace(/_/g, '/')),
      );

      if (!payload.storeId || !payload.storeName || !payload.amount || !payload.exp) {
        throw new Error('invalid_format');
      }

      // 프론트 만료 검증 (exp는 Unix timestamp 초 단위)
      if (Date.now() / 1000 > payload.exp) {
        setScanError('QR 코드가 만료되었습니다. 소상공인에게 QR을 다시 생성해달라고 요청하세요.');
        resumeScan();
        return;
      }

      setScannedToken(raw);
      setScannedMeta({ storeName: payload.storeName, amount: payload.amount });
      setScanError('');
      setShowConfirmModal(true);
    } catch {
      setScanError('유효하지 않은 QR 코드입니다. 다시 스캔해주세요.');
      resumeScan();
    }
  };

  // 스캔 재개 헬퍼
  const resumeScan = () => {
    isScanningRef.current = false;
    animFrameRef.current = requestAnimationFrame(scanLoop);
  };

  // ---------------------------------------------------------------------------
  // 결제 처리
  // ---------------------------------------------------------------------------
  const handlePayment = async () => {
    if (!scannedToken) return;
    setIsSubmitting(true);

    try {
      // TODO: 실제 연동 시 Mock 제거
      // await axios.post('/api/payment/execute', {
      //   qrToken: scannedToken,
      //   beneficiaryId: authStore.userId,
      // });
      await new Promise((res) => setTimeout(res, 1000)); // Mock
      navigate('/pay/success');
    } catch (err) {
      const errorType: PaymentErrorType =
        (err as { response?: { data?: { error?: PaymentErrorType } } })?.response?.data?.error ??
        'unknown';

      if (errorType === 'expired' || errorType === 'invalid_token' || errorType === 'already_used') {
        setShowConfirmModal(false);
        setScanError(
          errorType === 'already_used'
            ? '이미 사용된 QR 코드입니다. 소상공인에게 QR을 다시 생성해달라고 요청하세요.'
            : 'QR 코드가 만료되었습니다. 소상공인에게 QR을 다시 생성해달라고 요청하세요.',
        );
        resumeScan();
      } else if (errorType === 'insufficient_balance') {
        navigate('/pay/fail?type=insufficient');
      } else {
        navigate('/pay/fail?type=unknown');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  // ---------------------------------------------------------------------------
  // 렌더
  // ---------------------------------------------------------------------------
  return (
    <PageShell>
      <Header title="QR 스캔" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-6">
        {/* ---------------------------------------------------------------- */}
        {/* 권한 확인 중                                                      */}
        {/* ---------------------------------------------------------------- */}
        {permission === 'checking' && (
          <div className="flex flex-col items-center justify-center gap-3 py-20">
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
              카메라 권한을 확인하는 중입니다...
            </p>
          </div>
        )}

        {/* ---------------------------------------------------------------- */}
        {/* 권한 거부 안내                                                    */}
        {/* ---------------------------------------------------------------- */}
        {permission === 'denied' && (
          <div className="flex flex-col items-center justify-center gap-4 py-20 text-center">
            <div
              className="flex items-center justify-center rounded-full"
              style={{ width: 64, height: 64, background: 'var(--danger-bg)' }}
            >
              <CameraOff size={32} style={{ color: 'var(--danger)' }} />
            </div>
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
              }}
            >
              카메라 접근 권한이 필요합니다
            </p>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
              QR 결제를 위해 카메라 권한을 허용해주세요.
              <br />
              브라우저 설정 → 사이트 설정 → 카메라에서 변경할 수 있습니다.
            </p>
            <Button variant="secondary" size="md" onClick={() => window.location.reload()}>
              권한 설정 후 다시 시도
            </Button>
          </div>
        )}

        {/* ---------------------------------------------------------------- */}
        {/* 카메라 뷰파인더                                                   */}
        {/* ---------------------------------------------------------------- */}
        {permission === 'granted' && (
          <div className="flex flex-col items-center gap-4">
            <div
              className="relative overflow-hidden rounded-2xl"
              style={{ width: '100%', maxWidth: 320, aspectRatio: '1 / 1' }}
            >
              <video
                ref={videoRef}
                className="h-full w-full object-cover"
                autoPlay
                playsInline
                muted
              />
              <canvas ref={canvasRef} className="hidden" />

              {/* 스캔 가이드 오버레이 */}
              <div
                className="absolute inset-0 flex items-center justify-center"
                style={{ pointerEvents: 'none' }}
              >
                <div
                  style={{
                    width: 200,
                    height: 200,
                    border: '2px solid var(--primary)',
                    borderRadius: 'var(--radius-lg)',
                    opacity: 0.8,
                  }}
                />
              </div>
            </div>

            <p
              className="text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              소상공인이 제시한 QR 코드를 화면에 맞춰주세요
            </p>

            {/* 스캔 에러 */}
            {scanError && (
              <div
                className="flex w-full items-start gap-2 rounded-xl p-3"
                style={{ background: 'var(--danger-bg)' }}
              >
                <AlertCircle
                  size={16}
                  style={{ color: 'var(--danger)', flexShrink: 0, marginTop: 2 }}
                />
                <p style={{ fontSize: 'var(--font-caption)', color: 'var(--danger)' }}>
                  {scanError}
                </p>
              </div>
            )}
          </div>
        )}
      </div>

      {/* ------------------------------------------------------------------ */}
      {/* 결제 확인 모달                                                      */}
      {/* ------------------------------------------------------------------ */}
      {showConfirmModal && scannedMeta && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 px-4"
          onClick={() => {
            setShowConfirmModal(false);
            resumeScan();
          }}
        >
          <div
            className="flex w-full max-w-sm flex-col gap-4 p-6"
            style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
              }}
            >
              결제 확인
            </p>

            <div className="flex flex-col gap-3">
              {[
                { label: '가맹점', value: scannedMeta.storeName },
                { label: '결제 금액', value: `${scannedMeta.amount} RFL` },
                {
                  label: '원화 환산',
                  value: `≈ ${(scannedMeta.amount * 1000).toLocaleString()}원`,
                },
              ].map((row) => (
                <div key={row.label} className="flex items-center justify-between">
                  <p
                    style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}
                  >
                    {row.label}
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--foreground)',
                    }}
                  >
                    {row.value}
                  </p>
                </div>
              ))}
            </div>

            <div style={{ borderTop: '1px solid var(--border)' }} />

            <div className="grid grid-cols-2 gap-3">
              <Button
                variant="secondary"
                size="md"
                fullWidth
                onClick={() => {
                  setShowConfirmModal(false);
                  resumeScan();
                }}
              >
                취소
              </Button>
              <Button
                variant="primary"
                size="md"
                fullWidth
                disabled={isSubmitting}
                onClick={handlePayment}
              >
                {isSubmitting ? '처리 중...' : '결제 승인'}
              </Button>
            </div>
          </div>
        </div>
      )}
    </PageShell>
  );
}
