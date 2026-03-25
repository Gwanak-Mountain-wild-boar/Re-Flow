import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Chip from '@/components/chip';
import { MOCK_PAYMENTS } from '@/constants/mockData';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type PeriodType = 'today' | '1week' | '1month' | '3month' | '';

// ---------------------------------------------------------------------------
// 빠른 선택 칩 정의
// ---------------------------------------------------------------------------
const PERIOD_CHIPS: { label: string; value: PeriodType }[] = [
  { label: '오늘', value: 'today' },
  { label: '1주일', value: '1week' },
  { label: '1개월', value: '1month' },
  { label: '3개월', value: '3month' },
];

// ---------------------------------------------------------------------------
// 기간 필터 유틸
// ---------------------------------------------------------------------------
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

// payment.date 형식: 'YYYY-MM-DD HH:mm'
function parsePaymentDate(dateStr: string): Date {
  return new Date(dateStr.replace(' ', 'T'));
}

// ---------------------------------------------------------------------------
// PaymentHistoryPage
// ---------------------------------------------------------------------------
export function PaymentHistoryPage() {
  const navigate = useNavigate();
  const [period, setPeriod] = useState<PeriodType>('1month');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  // 빠른 선택 칩 클릭 시 직접 입력 날짜 초기화
  const handlePeriodClick = (value: PeriodType) => {
    setPeriod(value);
    setStartDate('');
    setEndDate('');
  };

  // 직접 입력 시 칩 비활성화
  const handleStartDateChange = (value: string) => {
    setStartDate(value);
    setPeriod('');
  };

  const handleEndDateChange = (value: string) => {
    setEndDate(value);
    setPeriod('');
  };

  // 필터 적용
  const filteredPayments = MOCK_PAYMENTS.filter((payment) => {
    const payDate = parsePaymentDate(payment.date);

    // period 기반 필터
    if (period) {
      const range = getDateRange(period);
      if (!range) return true;
      return payDate >= range.from && payDate <= range.to;
    }

    // 직접 입력 기반 필터
    if (startDate && endDate) {
      const from = new Date(startDate);
      const to = new Date(endDate);
      to.setHours(23, 59, 59, 999);
      return payDate >= from && payDate <= to;
    }

    // 필터 없음 — 전체 표시
    return true;
  });

  const totalRFL = filteredPayments.reduce((sum, p) => sum + p.amountRFL, 0);

  return (
    <PageShell>
      <Header title="결제 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        {/* ---------------------------------------------------------------- */}
        {/* 기간 설정 영역                                                    */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex flex-col gap-3">
          {/* 빠른 선택 칩 */}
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

          {/* 직접 입력 날짜 피커 */}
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

        {/* ---------------------------------------------------------------- */}
        {/* 합계 카드                                                         */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            선택 기간 합계
          </p>
          <p
            style={{
              fontSize: 'var(--font-h2)',
              fontWeight: 'var(--weight-bold)',
              color: 'var(--foreground)',
              marginTop: 4,
            }}
          >
            {totalRFL.toFixed(3)} RFL
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', marginTop: 4 }}>
            총 {filteredPayments.length}건
          </p>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 결제 내역 리스트                                                  */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex flex-col gap-3">
          {filteredPayments.length === 0 ? (
            <p
              className="py-10 text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              선택 기간 내 결제 내역이 없습니다
            </p>
          ) : (
            filteredPayments.map((payment) => (
              <Card key={payment.id}>
                <div className="flex items-start justify-between">
                  {/* 좌측 */}
                  <div className="flex flex-col">
                    <p
                      style={{
                        fontSize: 'var(--font-body)',
                        fontWeight: 'var(--weight-semibold)',
                        color: 'var(--foreground)',
                      }}
                    >
                      {payment.merchant}
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-caption)',
                        color: 'var(--muted-foreground)',
                        marginTop: 2,
                      }}
                    >
                      {payment.date}
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-micro)',
                        color: 'var(--muted-foreground)',
                        marginTop: 4,
                      }}
                    >
                      {payment.id}
                    </p>
                  </div>

                  {/* 우측 금액 */}
                  <p
                    style={{
                      fontSize: 'var(--font-h3)',
                      fontWeight: 'var(--weight-bold)',
                      color: 'var(--danger)',
                      flexShrink: 0,
                    }}
                  >
                    -{payment.amountRFL.toFixed(1)} RFL
                  </p>
                </div>
              </Card>
            ))
          )}
        </div>
      </div>
    </PageShell>
  );
}
