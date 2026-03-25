import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { getDonationDetail } from '@/api/donation';

const STATUS_LABEL: Record<string, string> = {
  COMPLETED: '기부 완료',
  PENDING: '처리 중',
  CANCELED: '기부 취소',
};

const STATUS_TAG_CLASS: Record<string, string> = {
  COMPLETED: 'tag tag-done',
  PENDING: 'tag tag-ongoing',
  CANCELED: 'tag tag-cancel',
};

interface DonationDetailPageProps {
  id: string;
}

export function DonationDetailPage({ id }: DonationDetailPageProps) {
  const navigate = useNavigate();
  const [showExtra, setShowExtra] = useState(false);
  const [showCancelModal, setShowCancelModal] = useState(false);
  const donationId = Number(id);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['donationDetail', donationId],
    queryFn: () => getDonationDetail(donationId),
    enabled: Number.isFinite(donationId) && donationId > 0,
  });

  const donation = data?.data;
  const statusLabel = donation ? STATUS_LABEL[donation.status] ?? donation.status : '';
  const statusClass = donation ? STATUS_TAG_CLASS[donation.status] ?? 'tag' : 'tag';
  const canCancel = donation?.status === 'COMPLETED' || donation?.status === 'PENDING';

  const handleCancelConfirm = () => {
    alert('기부 취소 API는 아직 연결되지 않았습니다.');
    setShowCancelModal(false);
  };

  if (!Number.isFinite(donationId) || donationId <= 0) {
    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content">
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>
              올바르지 않은 기부 ID입니다.
            </p>
          </Card>
        </div>
      </PageShell>
    );
  }

  if (isLoading) {
    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content">
          <p
            className="py-10 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            기부 상세를 불러오는 중입니다.
          </p>
        </div>
      </PageShell>
    );
  }

  if (isError || !donation) {
    const message =
      error instanceof Error ? error.message : '기부 상세 정보를 불러오지 못했습니다.';

    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content">
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>{message}</p>
          </Card>
        </div>
      </PageShell>
    );
  }

  const infoRows = [
    { label: '기부 ID', value: String(donation.donationId) },
    { label: '기부 일시', value: donation.createdAt },
    { label: '지역', value: donation.regionName ?? `지역 코드 ${donation.regionCode}` },
    { label: '토큰 수량', value: `${donation.tokenAmount.toLocaleString()} TOK` },
    ...(typeof donation.amount === 'number'
      ? [{ label: '금액', value: `${donation.amount.toLocaleString()}원` }]
      : []),
  ];

  return (
    <PageShell>
      <Header title="기부 상세" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        <Card>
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
            <span className={statusClass}>{statusLabel}</span>
          </div>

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

        <Card>
          <button
            type="button"
            className="flex w-full items-center justify-between"
            onClick={() => setShowExtra((prev) => !prev)}
          >
            <span
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              추가 정보
            </span>
            <span style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
              {showExtra ? '닫기' : '보기'}
            </span>
          </button>

          {showExtra && (
            <div className="mt-3 pt-3" style={{ borderTop: '1px solid var(--border)' }}>
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                상태
              </p>
              <p style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)', marginTop: 4 }}>
                {statusLabel}
              </p>
              {donation.donationType && (
                <p
                  style={{
                    fontSize: 'var(--font-caption)',
                    color: 'var(--muted-foreground)',
                    marginTop: 8,
                  }}
                >
                  유형: {donation.donationType}
                </p>
              )}
            </div>
          )}
        </Card>

        {canCancel && (
          <div className="flex flex-col gap-3">
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
              취소 버튼은 유지했고, 실제 취소 API는 아직 연결 전입니다.
            </p>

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
              취소 기능은 아직 API 연결 전입니다.
            </p>
            <div className="grid grid-cols-2 gap-3">
              <Button variant="secondary" size="md" fullWidth onClick={() => setShowCancelModal(false)}>
                닫기
              </Button>
              <Button variant="danger" size="md" fullWidth onClick={handleCancelConfirm}>
                확인
              </Button>
            </div>
          </div>
        </div>
      )}
    </PageShell>
  );
}

export default DonationDetailPage;
