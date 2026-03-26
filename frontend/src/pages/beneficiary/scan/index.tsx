import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { CameraOff } from 'lucide-react';
import jsQR from 'jsqr';
import api from '@/api/axios';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Button from '@/components/button/button';
import type { QrPayload, PaymentErrorCode } from '@/types/payment';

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
  const [scannedPayload, setScannedPayload] = useState<QrPayload | null>(null);
  const [showConfirmModal, setShowConfirmModal] = useState(false);
  const [showPinModal, setShowPinModal] = useState(false);
  const [pinCode, setPinCode] = useState('');
  const [pinError, setPinError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [scanError, setScanError] = useState('');

  const videoRef = useRef<HTMLVideoElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const animFrameRef = useRef<number>(0);
  const isScanningRef = useRef(false);
  const streamRef = useRef<MediaStream | null>(null);

  // ---------------------------------------------------------------------------
  // 1. 카메라 권한 및 스트림 획득 (최초 1회 실행)
  // ---------------------------------------------------------------------------
  useEffect(() => {
    const startCamera = async () => {
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: 'environment' } },
        });
        streamRef.current = stream;
        setPermission('granted'); // 상태를 변경하여 화면에 <video>를 그리도록 유도
      } catch (err) {
        if ((err as Error).name === 'NotAllowedError') {
          setPermission('denied');
        } else {
          // 후면 카메라 실패 시 전면/기본 카메라로 재시도
          try {
            const fallbackStream = await navigator.mediaDevices.getUserMedia({ video: true });
            streamRef.current = fallbackStream;
            setPermission('granted');
          } catch {
            setPermission('denied');
          }
        }
      }
    };

    startCamera();

    return () => {
      cancelAnimationFrame(animFrameRef.current);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
      }
    };
  }, []);

  // ---------------------------------------------------------------------------
  // 2. <video> 태그가 화면에 그려진 직후에 스트림을 연결하고 재생 (permission 변경 시 실행)
  // ---------------------------------------------------------------------------
  useEffect(() => {
    if (permission === 'granted' && videoRef.current && streamRef.current) {
      // 이제 videoRef가 null이 아니므로 안전하게 스트림을 연결합니다.
      videoRef.current.srcObject = streamRef.current;

      videoRef.current.play().then(() => {
        // 영상 재생이 성공하면 QR 스캔 루프 시작
        scanLoop();
      }).catch((error) => {
        console.warn('자동 재생 거부됨. onloadedmetadata 대기', error);
      });

      // 만약 play()가 즉시 안 될 경우를 대비한 폴백(Fallback)
      videoRef.current.onloadedmetadata = () => {
        videoRef.current?.play().catch(() => {});
        scanLoop();
      };
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [permission]); // permission이 'checking'에서 'granted'로 바뀔 때 딱 한 번 실행됨
  // ---------------------------------------------------------------------------
  // QR 스캔 루프
  // ---------------------------------------------------------------------------
  const scanLoop = () => {
    const video = videoRef.current;
    const canvas = canvasRef.current;

    if (!video || !canvas || video.readyState !== video.HAVE_ENOUGH_DATA) {
      animFrameRef.current = requestAnimationFrame(scanLoop);
      return;
    }

    if (isScanningRef.current) {
      // 스캔 처리 중 — resumeScan()이 루프를 재시작함
      return;
    }

    const ctx = canvas.getContext('2d', { willReadFrequently: true })!;
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    ctx.drawImage(video, 0, 0);

    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const code = jsQR(imageData.data, canvas.width, canvas.height);

    if (code && code.data) {
      isScanningRef.current = true;
      cancelAnimationFrame(animFrameRef.current);
      handleQrDetected(code.data);
      return;
    }

    animFrameRef.current = requestAnimationFrame(scanLoop);
  };

  const resumeScan = () => {
    isScanningRef.current = false;
    animFrameRef.current = requestAnimationFrame(scanLoop);
  };

  // ---------------------------------------------------------------------------
  // QR 디코딩 (JSON 파싱)
  // ---------------------------------------------------------------------------
  const handleQrDetected = (raw: string) => {
    try {
      const payload: QrPayload = JSON.parse(raw);

      if (
        !payload.paymentId ||
        !payload.storeUserId ||
        !payload.amount ||
        !payload.expiredAt
      ) {
        throw new Error('invalid_format');
      }

      // 만료 검증 (expiredAt은 ISO 문자열)
      if (Date.now() > new Date(payload.expiredAt).getTime()) {
        setScanError('만료된 QR코드입니다.');
        resumeScan();
        return;
      }

      setScannedPayload(payload);
      setScanError('');
      setShowConfirmModal(true);
    } catch {
      setScanError('유효하지 않은 QR코드입니다.');
      resumeScan();
    }
  };

  // ---------------------------------------------------------------------------
  // 결제 처리
  // ---------------------------------------------------------------------------
  const handlePayment = async () => {
    if (!scannedPayload || pinCode.length !== 6) return;
    setIsSubmitting(true);
    setPinError('');

    const idempotencyKey = crypto.randomUUID();

    try {
      const res = await api.post(
        '/api/payments/pay',
        {
          storeUserId: scannedPayload.storeUserId,
          amount: scannedPayload.amount,
          pinCode,
          paymentId: scannedPayload.paymentId,
        },
        { headers: { 'Idempotency-Key': idempotencyKey } },
      );

      navigate('/pay/success', {
        state: {
          txHash: res.data.data?.onchainTxHash,
          amount: scannedPayload.amount,
          storeName: scannedPayload.storeName,
        },
      });
    } catch (err: unknown) {
      const code: PaymentErrorCode = (err as any)?.response?.data?.code ?? 'UNKNOWN';

      if (code === 'INVALID_PIN') {
        setPinError('핀코드가 올바르지 않습니다. 다시 입력해주세요.');
        setPinCode('');
      } else if (code === 'EXPIRED_QR' || code === 'ALREADY_USED' || code === 'INVALID_TOKEN') {
        setShowPinModal(false);
        setShowConfirmModal(false);
        setScanError(
          code === 'ALREADY_USED'
            ? '이미 처리된 QR코드입니다.'
            : '만료된 QR코드입니다.',
        );
        resumeScan();
      } else if (code === 'INSUFFICIENT_BALANCE') {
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
        {/* 권한 확인 중 */}
        {permission === 'checking' && (
          <div className="flex flex-col items-center justify-center gap-3 py-20">
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
              카메라 권한을 확인하는 중입니다...
            </p>
          </div>
        )}

        {/* 권한 거부 안내 */}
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

        {/* 카메라 뷰파인더 */}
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
              QR 코드를 화면에 맞춰주세요
            </p>

          </div>
        )}
      </div>

      {/* 결제 확인 모달 */}
      {showConfirmModal && scannedPayload && (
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
                { label: '가맹점', value: scannedPayload.storeName },
                {
                  label: '결제 금액',
                  value: `${(scannedPayload.amount).toFixed(3)} RFL`,
                },
                {
                  label: '원화 환산',
                  value: `≈ ${(scannedPayload.amount * 1000).toLocaleString()}원`,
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
                onClick={() => {
                  setShowConfirmModal(false);
                  setShowPinModal(true);
                }}
              >
                확인
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 핀코드 입력 모달 */}
      {showPinModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 px-4">
          <div
            className="flex w-full max-w-sm flex-col gap-4 p-6"
            style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
          >
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
              }}
            >
              핀코드 입력
            </p>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
              등록한 6자리 핀코드를 입력해주세요
            </p>

            <input
              className="input-base text-center"
              type="password"
              inputMode="numeric"
              maxLength={6}
              placeholder="••••••"
              value={pinCode}
              onChange={(e) => setPinCode(e.target.value.replace(/[^0-9]/g, ''))}
              style={{ letterSpacing: '0.5em', fontSize: 'var(--font-h2)' }}
            />

            {pinError && (
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--danger)' }}>
                {pinError}
              </p>
            )}

            <div className="grid grid-cols-2 gap-3">
              <Button
                variant="secondary"
                size="md"
                fullWidth
                onClick={() => {
                  setShowPinModal(false);
                  setShowConfirmModal(true);
                  setPinCode('');
                  setPinError('');
                }}
              >
                이전
              </Button>
              <Button
                variant="primary"
                size="md"
                fullWidth
                disabled={pinCode.length !== 6 || isSubmitting}
                onClick={handlePayment}
              >
                {isSubmitting ? '처리 중...' : '결제'}
              </Button>
            </div>
          </div>
        </div>
      )}
      {/* 에러 모달 */}
      {scanError && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 px-4">
          <div
            className="flex w-full max-w-sm flex-col gap-4 p-6"
            style={{ background: 'var(--card)', borderRadius: 'var(--radius-xl)' }}
          >
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--danger)',
              }}
            >
              오류
            </p>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}>
              {scanError}
            </p>
            <Button
              variant="primary"
              size="md"
              fullWidth
              onClick={() => setScanError('')}
            >
              확인
            </Button>
          </div>
        </div>
      )}
    </PageShell>
  );
}
