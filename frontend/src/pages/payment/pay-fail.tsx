import { useNavigate, useSearchParams } from 'react-router-dom';
import { XCircle } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Button from '@/components/button/button';

// ---------------------------------------------------------------------------
// 에러 타입별 메시지 상수
// ---------------------------------------------------------------------------
const ERROR_MESSAGES: Record<string, { title: string; description: string }> = {
  insufficient: {
    title: '잔액 부족',
    description: '보유 RFL이 부족합니다.',
  },
  signature_rejected: {
    title: '서명 거부',
    description: 'MetaMask 서명이 취소되었습니다.',
  },
  network_error: {
    title: '네트워크 오류',
    description: '네트워크 오류가 발생했습니다. 다시 시도해주세요.',
  },
  merchant_not_found: {
    title: '가맹점 오류',
    description: '가맹점 정보를 확인할 수 없습니다.',
  },
};

const DEFAULT_ERROR = {
  title: '결제 실패',
  description: '알 수 없는 오류가 발생했습니다.',
};

// ---------------------------------------------------------------------------
// PayFailPage
// ---------------------------------------------------------------------------
export default function PayFailPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const type = searchParams.get('type') ?? '';
  const error = ERROR_MESSAGES[type] ?? DEFAULT_ERROR;

  return (
    <PageShell>
      <div
        className="flex flex-col items-center justify-center"
        style={{ minHeight: '100vh', padding: '0 16px' }}
      >
        {/* 실패 아이콘 */}
        <div
          style={{
            background: 'var(--danger-bg)',
            borderRadius: '50%',
            padding: 20,
          }}
        >
          <XCircle size={64} style={{ color: 'var(--danger)' }} />
        </div>

        {/* 실패 제목 */}
        <p
          className="text-center"
          style={{
            fontSize: 'var(--font-h2)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
            marginTop: 16,
          }}
        >
          {error.title}
        </p>

        {/* 실패 설명 */}
        <p
          className="text-center"
          style={{
            fontSize: 'var(--font-body)',
            color: 'var(--muted-foreground)',
            marginTop: 8,
          }}
        >
          {error.description}
        </p>

        {/* 버튼 영역 */}
        <div className="mt-8 flex w-full flex-col gap-3">
          <Button variant="primary" size="md" fullWidth onClick={() => navigate(-1)}>
            다시 시도
          </Button>
          <Button
            variant="secondary"
            size="md"
            fullWidth
            onClick={() => navigate('/app?role=beneficiary')}
          >
            홈으로 이동
          </Button>
        </div>
      </div>
    </PageShell>
  );
}
