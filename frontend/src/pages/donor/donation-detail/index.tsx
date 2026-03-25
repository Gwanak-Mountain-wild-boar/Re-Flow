import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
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

function formatDateTime(value: string) {
  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date);
}

export function DonationDetailPage({ id }: DonationDetailPageProps) {
  const navigate = useNavigate();
  const donationId = Number(id);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['donationDetail', donationId],
    queryFn: () => getDonationDetail(donationId),
    enabled: Number.isFinite(donationId) && donationId > 0,
  });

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

  if (isError || !data) {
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

  const statusLabel = STATUS_LABEL[data.status] ?? data.status;
  const statusClass = STATUS_TAG_CLASS[data.status] ?? 'tag';

  const infoRows = [
    { label: '기부 ID', value: String(data.donationId) },
    { label: '지역 코드', value: String(data.regionCode) },
    { label: '토큰 수량', value: data.tokenAmount.toLocaleString() },
    { label: '상태', value: statusLabel },
    { label: '생성 일시', value: formatDateTime(data.createdAt) },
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
              기부 상세 정보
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
      </div>
    </PageShell>
  );
}

export default DonationDetailPage;
