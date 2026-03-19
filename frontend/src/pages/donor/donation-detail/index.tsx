import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import type { DonationStatus } from '@/types/donor';
import { MOCK_DONATIONS } from '@/constants/mockData';

// ---------------------------------------------------------------------------
// 상태 태그 클래스 매핑
// ---------------------------------------------------------------------------
const STATUS_TAG_CLASS: Record<DonationStatus, string> = {
  '기부 완료': 'tag tag-done',
  '분배 완료': 'tag tag-done',
  '기부 취소': 'tag tag-cancel',
};

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface DonationDetailPageProps {
  id: string;
}

// ---------------------------------------------------------------------------
// DonationDetailPage
// ---------------------------------------------------------------------------
export function DonationDetailPage({ id }: DonationDetailPageProps) {
  const navigate = useNavigate();
  const [showTx, setShowTx] = useState(false);
  const [showCancelModal, setShowCancelModal] = useState(false);

  const donation = MOCK_DONATIONS.find((d) => d.id === id) ?? MOCK_DONATIONS[0];

  const canCancel = donation.status === '기부 완료' || donation.status === '분배 완료';

  const handleCancelConfirm = () => {
    alert('기부가 취소되었습니다!');
    navigate(-1);
  };

  // 정보 행 데이터
  const infoRows = [
    { label: '기부 ID', value: donation.id },
    { label: '기부 일시', value: donation.date },
    { label: '기부 지역', value: donation.region },
    { label: '기부 금액', value: `${donation.amountRFL.toFixed(3)} RFL` },
  ];

  return (
    <PageShell>
      <Header title="기부 상세" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        {/* ---------------------------------------------------------------- */}
        {/* 기부 정보 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          {/* 카드 상단 */}
          <div className="mb-3 flex items-center justify-between">
            <span
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              기부 정보
            </span>
            <span className={STATUS_TAG_CLASS[donation.status]}>{donation.status}</span>
          </div>

          {/* 정보 행 목록 */}
          {infoRows.map((row, idx) => (
            <div
              key={row.label}
              className="flex items-center justify-between py-3"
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

        {/* ---------------------------------------------------------------- */}
        {/* 검증 정보 토글 카드                                               */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          {/* 토글 버튼 */}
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

          {/* 토글 콘텐츠 */}
          {showTx && donation.txHash && (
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
                {donation.txHash}
              </p>
              <p
                style={{
                  fontSize: 'var(--font-caption)',
                  color: 'var(--muted-foreground)',
                  marginTop: 8,
                }}
              >
                {donation.date} (KST)
              </p>
            </div>
          )}
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 기부 취소 영역 (기부 완료 / 분배 완료 상태만 표시)               */}
        {/* ---------------------------------------------------------------- */}
        {canCancel && (
          <div className="flex flex-col gap-3">
            {/* 안내 문구 */}
            <div className="flex flex-col gap-1">
              {donation.status === '분배 완료' && (
                <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                  일부 사용된 기부금은 미사용 잔여분만 반환됩니다.
                </p>
              )}
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                월말 정산 처리 후에는 취소가 불가합니다.
              </p>
            </div>

            {/* 기부 취소 버튼 */}
            <Button
              variant="danger"
              size="md"
              fullWidth
              onClick={() => setShowCancelModal(true)}
            >
              기부 취소
            </Button>
          </div>
        )}
      </div>

      {/* ------------------------------------------------------------------ */}
      {/* 취소 확인 모달 (중앙 모달 패턴)                                    */}
      {/* ------------------------------------------------------------------ */}
      {showCancelModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center px-4 bg-black/50"
          onClick={() => setShowCancelModal(false)}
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
                marginBottom: 8,
              }}
            >
              기부를 취소할까요?
            </p>
            <p
              style={{
                fontSize: 'var(--font-body)',
                color: 'var(--muted-foreground)',
                marginBottom: 20,
              }}
            >
              취소 시 기부금이 지갑으로 반환됩니다.
            </p>
            <div className="grid grid-cols-2 gap-3">
              <Button variant="secondary" size="md" fullWidth onClick={() => setShowCancelModal(false)}>
                닫기
              </Button>
              <Button variant="danger" size="md" fullWidth onClick={handleCancelConfirm}>
                취소 확인
              </Button>
            </div>
          </div>
        </div>
      )}
    </PageShell>
  );
}
