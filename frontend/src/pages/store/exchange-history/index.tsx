import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Info } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { getStoreExchangeHistory } from '@/api/store';

const PAGE_SIZE = 10;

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

function formatPeriod(period: string) {
  if (!/^\d{6}$/.test(period)) {
    return period;
  }

  const year = period.slice(0, 4);
  const month = Number(period.slice(4, 6));
  return `${year}년 ${month}월`;
}

export function ExchangeHistoryPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, error, isFetching } = useQuery({
    queryKey: ['storeExchangeHistory', page],
    queryFn: () => getStoreExchangeHistory({ page, size: PAGE_SIZE }),
    placeholderData: (previousData) => previousData,
  });

  const items = data?.items ?? [];
  const totalPages = data ? Math.max(1, Math.ceil(data.totalElements / data.size)) : 1;
  const canGoPrev = page > 0;
  const canGoNext = !!data && page + 1 < totalPages;
  const totalTokenAmount = items.reduce((sum, item) => sum + item.tokenAmount, 0);
  const errorMessage =
    error instanceof Error ? error.message : '환급 내역 목록을 불러오지 못했습니다.';

  return (
    <PageShell>
      <Header title="환급 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        <Card>
          <div className="flex items-center gap-2">
            <Info size={16} style={{ color: 'var(--primary)', flexShrink: 0 }} />
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
              정산 완료된 환급 내역을 최신순으로 확인할 수 있습니다.
            </p>
          </div>
        </Card>

        <Card>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            현재 페이지 환급 합계
          </p>
          <p
            style={{
              fontSize: 'var(--font-h2)',
              fontWeight: 'var(--weight-bold)',
              color: 'var(--foreground)',
              marginTop: 4,
            }}
          >
            {totalTokenAmount.toLocaleString()} RFL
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
            환급 내역 목록을 불러오는 중입니다.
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
            조회된 환급 내역이 없습니다.
          </p>
        ) : (
          <div className="flex flex-col gap-3">
            {items.map((item) => (
              <Card key={item.transactionId}>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex flex-col">
                    <p
                      style={{
                        fontSize: 'var(--font-body)',
                        fontWeight: 'var(--weight-semibold)',
                        color: 'var(--foreground)',
                      }}
                    >
                      {formatPeriod(item.period)} 환급
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-caption)',
                        color: 'var(--muted-foreground)',
                        marginTop: 4,
                      }}
                    >
                      {formatDateTime(item.createdAt)}
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-micro)',
                        color: 'var(--muted-foreground)',
                        marginTop: 4,
                      }}
                    >
                      거래 ID {item.transactionId}
                    </p>
                  </div>

                  <p
                    style={{
                      fontSize: 'var(--font-h3)',
                      fontWeight: 'var(--weight-bold)',
                      color: 'var(--foreground)',
                      flexShrink: 0,
                    }}
                  >
                    {item.tokenAmount.toLocaleString()} RFL
                  </p>
                </div>
              </Card>
            ))}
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

export default ExchangeHistoryPage;
