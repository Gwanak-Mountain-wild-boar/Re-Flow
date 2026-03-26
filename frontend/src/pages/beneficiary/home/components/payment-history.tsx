import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Chip from '@/components/chip';
import Button from '@/components/button/button';
import { getBeneficiaryHistory } from '@/api/beneficiary';

type PeriodType = 'today' | '1week' | '1month' | '3month' | '';

const PAGE_SIZE = 10;

const PERIOD_CHIPS: { label: string; value: PeriodType }[] = [
  { label: '오늘', value: 'today' },
  { label: '1주일', value: '1week' },
  { label: '1개월', value: '1month' },
  { label: '3개월', value: '3month' },
];

function getDateRange(period: PeriodType): { from: Date; to: Date } | null {
  if (!period) return null;

  const to = new Date();
  const from = new Date();

  if (period === 'today') {
    from.setHours(0, 0, 0, 0);
    to.setHours(23, 59, 59, 999);
  } else if (period === '1week') {
    from.setDate(from.getDate() - 7);
  } else if (period === '1month') {
    from.setDate(from.getDate() - 30);
  } else if (period === '3month') {
    from.setDate(from.getDate() - 90);
  }

  return { from, to };
}

function parseHistoryDate(value: string) {
  return new Date(value);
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

export function PaymentHistoryPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [period, setPeriod] = useState<PeriodType>('1month');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  const { data, isLoading, isError, error, isFetching } = useQuery({
    queryKey: ['beneficiaryHistory', page],
    queryFn: () => getBeneficiaryHistory({ page, size: PAGE_SIZE }),
    placeholderData: (previousData) => previousData,
  });

  const handlePeriodClick = (value: PeriodType) => {
    setPeriod(value);
    setStartDate('');
    setEndDate('');
  };

  const handleStartDateChange = (value: string) => {
    setStartDate(value);
    setPeriod('');
  };

  const handleEndDateChange = (value: string) => {
    setEndDate(value);
    setPeriod('');
  };

  const items = data?.items ?? [];
  const totalPages = data ? Math.max(1, Math.ceil(data.totalElements / data.size)) : 1;
  const canGoPrev = page > 0;
  const canGoNext = !!data && page + 1 < totalPages;

  const filteredItems = items.filter((item) => {
    const historyDate = parseHistoryDate(item.createdAt);

    if (Number.isNaN(historyDate.getTime())) {
      return true;
    }

    if (period) {
      const range = getDateRange(period);
      if (!range) return true;
      return historyDate >= range.from && historyDate <= range.to;
    }

    if (startDate && endDate) {
      const from = new Date(startDate);
      const to = new Date(endDate);
      to.setHours(23, 59, 59, 999);
      return historyDate >= from && historyDate <= to;
    }

    return true;
  });

  const totalTokenAmount = filteredItems.reduce((sum, item) => sum + item.tokenAmount, 0);
  const errorMessage =
    error instanceof Error ? error.message : '토큰 입출금 목록을 불러오지 못했습니다.';

  return (
    <PageShell>
      <Header title="토큰 입출금 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        <div className="flex flex-col gap-3">
          <div className="flex gap-2 overflow-x-auto scrollbar-hide pb-1">
            {PERIOD_CHIPS.map((chip) => (
              <Chip
                key={chip.value}
                label={chip.label}
                active={period === chip.value}
                onClick={() => handlePeriodClick(chip.value)}
              />
            ))}
          </div>

          <div className="grid grid-cols-2 gap-2">
            <input
              type="date"
              className="input-base"
              value={startDate}
              onChange={(e) => handleStartDateChange(e.target.value)}
              style={{ color: startDate ? 'var(--foreground)' : 'var(--input-placeholder)' }}
            />
            <input
              type="date"
              className="input-base"
              value={endDate}
              onChange={(e) => handleEndDateChange(e.target.value)}
              style={{ color: endDate ? 'var(--foreground)' : 'var(--input-placeholder)' }}
            />
          </div>
        </div>

        <Card>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            현재 페이지 합계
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
            {data ? `${data.totalElements.toLocaleString()}건 중 ${filteredItems.length}건 표시` : '내역을 조회 중입니다.'}
          </p>
        </Card>

        {isLoading ? (
          <p
            className="py-10 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            토큰 입출금 목록을 불러오는 중입니다.
          </p>
        ) : isError ? (
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>{errorMessage}</p>
          </Card>
        ) : filteredItems.length === 0 ? (
          <p
            className="py-10 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            조회된 토큰 입출금 내역이 없습니다.
          </p>
        ) : (
          <div className="flex flex-col gap-3">
            {filteredItems.map((item) => (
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
                      {item.storeName}
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-caption)',
                        color: 'var(--muted-foreground)',
                        marginTop: 2,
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
                      color: 'var(--danger)',
                      flexShrink: 0,
                    }}
                  >
                    -{item.tokenAmount.toLocaleString()} RFL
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
