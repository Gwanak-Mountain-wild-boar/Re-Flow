import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { getDonationHistory } from '@/api/donation';

const PAGE_SIZE = 10;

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

export function DonorDonationHistoryPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, error, isFetching } = useQuery({
    queryKey: ['donationHistory', page],
    queryFn: () => getDonationHistory({ page, size: PAGE_SIZE }),
    placeholderData: (previousData) => previousData,
  });

  const items = data?.items ?? [];
  const totalPages = data ? Math.max(1, Math.ceil(data.totalElements / data.size)) : 1;
  const canGoPrev = page > 0;
  const canGoNext = !!data && page + 1 < totalPages;
  const errorMessage =
    error instanceof Error ? error.message : '기부 내역을 불러오지 못했습니다.';

  return (
    <PageShell>
      <Header title="내 기부 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        <Card>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            전체 기부 건수
          </p>
          <p
            style={{
              fontSize: 'var(--font-h2)',
              fontWeight: 'var(--weight-bold)',
              color: 'var(--foreground)',
              marginTop: 4,
            }}
          >
            {(data?.totalElements ?? 0).toLocaleString()}건
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 4 }}>
            {data ? `${data.page + 1} / ${totalPages} 페이지` : '내역을 조회 중입니다.'}
          </p>
        </Card>

        {isLoading ? (
          <p
            className="py-10 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            기부 내역을 불러오는 중입니다.
          </p>
        ) : isError ? (
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>{errorMessage}</p>
          </Card>
        ) : items.length === 0 ? (
          <p
            className="py-10 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            아직 기부 내역이 없습니다.
          </p>
        ) : (
          <div className="flex flex-col gap-3">
            {items.map((item) => {
              const statusLabel = STATUS_LABEL[item.status] ?? item.status;
              const statusClass = STATUS_TAG_CLASS[item.status] ?? 'tag';

              return (
                <button
                  key={item.donationId}
                  type="button"
                  className="w-full text-left"
                  onClick={() => navigate(`/donor?view=detail&id=${item.donationId}`)}
                >
                  <Card interactive>
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex flex-col">
                        <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                          {formatDateTime(item.createdAt)}
                        </p>
                        <p
                          style={{
                            fontSize: 'var(--font-body)',
                            fontWeight: 'var(--weight-semibold)',
                            color: 'var(--foreground)',
                            marginTop: 4,
                          }}
                        >
                          {item.regionName ?? `지역 코드 ${item.regionCode}`}
                        </p>
                        <p
                          style={{
                            fontSize: 'var(--font-micro)',
                            color: 'var(--muted-foreground)',
                            marginTop: 4,
                          }}
                        >
                          기부 ID {item.donationId}
                        </p>
                      </div>

                      <div className="flex flex-col items-end gap-2">
                        <p
                          style={{
                            fontSize: 'var(--font-h3)',
                            fontWeight: 'var(--weight-bold)',
                            color: 'var(--foreground)',
                          }}
                        >
                          {item.tokenAmount.toLocaleString()} RFL
                        </p>
                        <span className={statusClass}>{statusLabel}</span>
                      </div>
                    </div>
                  </Card>
                </button>
              );
            })}
          </div>
        )}

        <div className="grid grid-cols-2 gap-3">
          <Button
            variant="secondary"
            size="md"
            fullWidth
            disabled={!canGoPrev || isFetching}
            onClick={() => setPage((current) => Math.max(0, current - 1))}
          >
            이전 페이지
          </Button>
          <Button
            variant="primary"
            size="md"
            fullWidth
            disabled={!canGoNext || isFetching}
            onClick={() => setPage((current) => current + 1)}
          >
            다음 페이지
          </Button>
        </div>
      </div>
    </PageShell>
  );
}

export default DonorDonationHistoryPage;
