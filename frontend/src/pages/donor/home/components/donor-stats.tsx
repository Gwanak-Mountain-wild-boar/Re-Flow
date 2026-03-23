import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import BottomNav from '@/components/bottom-nav';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
interface YearlySummary {
  count: number;
  amountKRW: number;
  regions: number;
}

interface MonthlyStatItem {
  month: string;
  count: number;
  amountKRW: number;
  issuedRFL: number;
  usedRFL: number;
}

// ---------------------------------------------------------------------------
// Mock 데이터 (이 파일에 선언)
// ---------------------------------------------------------------------------
const YEARLY_SUMMARY: Record<string, YearlySummary> = {
  '2026': { count: 6, amountKRW: 320_000, regions: 3 },
  '2025': { count: 12, amountKRW: 580_000, regions: 5 },
  '2024': { count: 4, amountKRW: 150_000, regions: 2 },
};

const MONTHLY_STATS: Record<string, MonthlyStatItem[]> = {
  '2026': [
    { month: '3월', count: 2, amountKRW: 80_000, issuedRFL: 80.0, usedRFL: 21.4 },
    { month: '2월', count: 1, amountKRW: 30_000, issuedRFL: 30.0, usedRFL: 30.0 },
    { month: '1월', count: 3, amountKRW: 210_000, issuedRFL: 210.0, usedRFL: 163.1 },
  ],
  '2025': [
    { month: '12월', count: 2, amountKRW: 100_000, issuedRFL: 100.0, usedRFL: 98.5 },
    { month: '11월', count: 3, amountKRW: 150_000, issuedRFL: 150.0, usedRFL: 142.0 },
    { month: '10월', count: 2, amountKRW: 80_000, issuedRFL: 80.0, usedRFL: 75.0 },
    { month: '9월', count: 1, amountKRW: 50_000, issuedRFL: 50.0, usedRFL: 50.0 },
    { month: '8월', count: 4, amountKRW: 200_000, issuedRFL: 200.0, usedRFL: 195.0 },
  ],
  '2024': [
    { month: '6월', count: 2, amountKRW: 80_000, issuedRFL: 80.0, usedRFL: 80.0 },
    { month: '3월', count: 2, amountKRW: 70_000, issuedRFL: 70.0, usedRFL: 65.0 },
  ],
};

const YEAR_OPTIONS = ['2026', '2025', '2024'];

// ---------------------------------------------------------------------------
// DonorStatsPage
// ---------------------------------------------------------------------------
export function DonorStatsPage() {
  const navigate = useNavigate();
  const [selectedYear, setSelectedYear] = useState('2026');

  const yearlySummary = YEARLY_SUMMARY[selectedYear];
  const monthlyStats = MONTHLY_STATS[selectedYear] ?? [];

  return (
    <PageShell>
      <Header title="기부 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4" style={{ paddingBottom: 96 }}>
        {/* ---------------------------------------------------------------- */}
        {/* 연도 선택 드롭다운                                               */}
        {/* ---------------------------------------------------------------- */}
        <select
          className="input-base"
          value={selectedYear}
          onChange={(e) => setSelectedYear(e.target.value)}
          style={{ color: 'var(--foreground)' }}
        >
          {YEAR_OPTIONS.map((year) => (
            <option key={year} value={year}>
              {year}년
            </option>
          ))}
        </select>

        {/* ---------------------------------------------------------------- */}
        {/* 연도별 요약 카드                                                  */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <p
            style={{
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
              paddingBottom: 12,
              marginBottom: 12,
              borderBottom: '1px solid var(--border)',
            }}
          >
            {selectedYear}년 기부 현황
          </p>

          <div className="grid grid-cols-3 gap-2">
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                기부 건수
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {yearlySummary.count}건
              </p>
            </div>
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                기부 금액
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {yearlySummary.amountKRW.toLocaleString()}원
              </p>
            </div>
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                혜택 지역
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {yearlySummary.regions}곳
              </p>
            </div>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 월별 상세 테이블 카드                                             */}
        {/* ---------------------------------------------------------------- */}
        <Card className="overflow-hidden p-0">
          {/* 테이블 헤더 */}
          <div
            className="grid grid-cols-5 py-3 px-4"
            style={{ background: 'var(--muted)' }}
          >
            {['월', '건수', '금액', '발행', '사용'].map((col, idx) => (
              <p
                key={col}
                style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}
                className={idx === 0 ? 'text-left' : 'text-right'}
              >
                {col}
              </p>
            ))}
          </div>

          {/* 테이블 행 */}
          {monthlyStats.length === 0 ? (
            <p
              className="py-10 text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              해당 연도의 기부 내역이 없습니다.
            </p>
          ) : (
            monthlyStats.map((row, idx) => (
              <div
                key={row.month}
                className="grid grid-cols-5 cursor-pointer py-3 px-4 hover:bg-[var(--muted)]"
                style={
                  idx < monthlyStats.length - 1
                    ? { borderBottom: '1px solid var(--border)' }
                    : undefined
                }
                onClick={() => navigate(`/donor?view=month&year=${selectedYear}&month=${row.month}`)}
              >
                <p
                  className="text-left"
                  style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}
                >
                  {row.month}
                </p>
                <p
                  className="text-right"
                  style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}
                >
                  {row.count}건
                </p>
                <p
                  className="text-right"
                  style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}
                >
                  {row.amountKRW.toLocaleString()}원
                </p>
                <p
                  className="text-right"
                  style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}
                >
                  {row.issuedRFL.toFixed(1)}
                </p>
                <p
                  className="text-right"
                  style={{ fontSize: 'var(--font-body)', color: 'var(--foreground)' }}
                >
                  {row.usedRFL.toFixed(1)}
                </p>
              </div>
            ))
          )}
        </Card>
      </div>

      <BottomNav role="DONOR" />
    </PageShell>
  );
}
