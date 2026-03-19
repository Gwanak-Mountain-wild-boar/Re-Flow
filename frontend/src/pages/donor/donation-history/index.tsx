import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Chip from '@/components/chip';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type FilterType = 'all' | 'donation' | 'usage' | 'settlement';

interface RegionHistoryItem {
  id: string;
  date: string;
  type: 'donation' | 'usage' | 'settlement';
  label: string;
  amountRFL: number;
  sign: '+' | '-';
}

// ---------------------------------------------------------------------------
// Mock 데이터 (지역 내역은 고정 데이터이므로 이 파일에 선언)
// ---------------------------------------------------------------------------
const REGION_WALLET_SUMMARY = {
  region: '서울특별시 강남구',
  totalKRW: 18_420_000,
  merchants: 312,
  beneficiaries: 1_842,
};

const REGION_HISTORY: RegionHistoryItem[] = [
  {
    id: 'DON-240312-00821',
    date: '2026-03-12 14:22',
    type: 'donation',
    label: '기부 발행',
    amountRFL: 50.0,
    sign: '+',
  },
  {
    id: 'PAY-001',
    date: '2026-03-12 18:05',
    type: 'usage',
    label: '가맹점 사용 (강남분식)',
    amountRFL: 12.0,
    sign: '-',
  },
  {
    id: 'PAY-002',
    date: '2026-03-11 15:20',
    type: 'usage',
    label: '가맹점 사용 (청년카페 오늘)',
    amountRFL: 9.5,
    sign: '-',
  },
  {
    id: 'DON-240228-00411',
    date: '2026-02-28 09:15',
    type: 'donation',
    label: '기부 발행',
    amountRFL: 30.0,
    sign: '+',
  },
  {
    id: 'PAY-003',
    date: '2026-02-25 11:05',
    type: 'usage',
    label: '가맹점 사용 (동네서점 파랑)',
    amountRFL: 2.0,
    sign: '-',
  },
  {
    id: 'SET-202602',
    date: '2026-02-28 23:59',
    type: 'settlement',
    label: '월말 정산',
    amountRFL: 29.8,
    sign: '-',
  },
];

// ---------------------------------------------------------------------------
// 유형별 금액 색상
// ---------------------------------------------------------------------------
const AMOUNT_COLOR: Record<RegionHistoryItem['type'], string> = {
  donation: 'var(--success)',
  usage: 'var(--danger)',
  settlement: 'var(--muted-foreground)',
};

// ---------------------------------------------------------------------------
// 필터 칩 정의
// ---------------------------------------------------------------------------
const FILTER_CHIPS: { label: string; value: FilterType }[] = [
  { label: '전체', value: 'all' },
  { label: '기부', value: 'donation' },
  { label: '사용', value: 'usage' },
  { label: '정산', value: 'settlement' },
];

// ---------------------------------------------------------------------------
// RegionWalletPage
// ---------------------------------------------------------------------------
export function RegionWalletPage() {
  const navigate = useNavigate();
  const [filter, setFilter] = useState<FilterType>('all');

  const summary = REGION_WALLET_SUMMARY;

  const filteredHistory =
    filter === 'all' ? REGION_HISTORY : REGION_HISTORY.filter((item) => item.type === filter);

  return (
    <PageShell>
      <Header title={`${summary.region} 기부 내역`} onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        {/* ---------------------------------------------------------------- */}
        {/* 지역 지갑 요약 카드                                               */}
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
            {summary.region}
          </p>

          <div className="grid grid-cols-3 gap-2">
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                누적 기부금
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {summary.totalKRW.toLocaleString()}원
              </p>
            </div>
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                참여 가맹점
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {summary.merchants.toLocaleString()}곳
              </p>
            </div>
            <div className="flex flex-col gap-1">
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                수혜자 수
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {summary.beneficiaries.toLocaleString()}명
              </p>
            </div>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 필터 칩 영역                                                      */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex gap-2 overflow-x-auto scrollbar-hide pb-1">
          {FILTER_CHIPS.map((chip) => (
            <Chip
              key={chip.value}
              label={chip.label}
              active={filter === chip.value}
              onClick={() => setFilter(chip.value)}
            />
          ))}
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* 내역 리스트                                                       */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex flex-col gap-3">
          {filteredHistory.map((item) => (
            <Card key={item.id}>
              <div className="flex items-start justify-between">
                {/* 좌측 */}
                <div className="flex flex-col">
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                    {item.date}
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--foreground)',
                      marginTop: 2,
                    }}
                  >
                    {item.label}
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-micro)',
                      color: 'var(--muted-foreground)',
                      marginTop: 4,
                    }}
                  >
                    {item.id}
                  </p>
                </div>

                {/* 우측 금액 */}
                <p
                  style={{
                    fontSize: 'var(--font-h3)',
                    fontWeight: 'var(--weight-bold)',
                    color: AMOUNT_COLOR[item.type],
                    flexShrink: 0,
                  }}
                >
                  {item.sign}
                  {item.amountRFL.toFixed(1)} RFL
                </p>
              </div>
            </Card>
          ))}

          {filteredHistory.length === 0 && (
            <p
              className="py-10 text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              해당 유형의 내역이 없습니다.
            </p>
          )}
        </div>
      </div>
    </PageShell>
  );
}

export default RegionWalletPage;
