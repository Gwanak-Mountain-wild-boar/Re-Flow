import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Info } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';

// ---------------------------------------------------------------------------
// 타입
// ---------------------------------------------------------------------------
type SettlementStatus = '완료' | '처리중' | '이의 신청';

interface SettlementItem {
  month: string;
  amountKRW: number;
  amountRFL: number;
  status: SettlementStatus;
}

// ---------------------------------------------------------------------------
// Mock 데이터 (이 파일에 선언)
// ---------------------------------------------------------------------------
const SETTLEMENT_LIST: SettlementItem[] = [
  { month: '2026-03', amountKRW: 1_240_000, amountRFL: 1240.0, status: '처리중' },
  { month: '2026-02', amountKRW: 980_000, amountRFL: 980.0, status: '이의 신청' },
  { month: '2026-01', amountKRW: 450_500, amountRFL: 450.5, status: '완료' },
];

// ---------------------------------------------------------------------------
// 월 드롭다운 옵션
// ---------------------------------------------------------------------------
const MONTH_OPTIONS = [
  { value: '2026-03', label: '2026년 3월' },
  { value: '2026-02', label: '2026년 2월' },
  { value: '2026-01', label: '2026년 1월' },
];

// ---------------------------------------------------------------------------
// 상태 태그 클래스 매핑
// ---------------------------------------------------------------------------
const STATUS_TAG_CLASS: Record<SettlementStatus, string> = {
  완료: 'tag tag-done',
  처리중: 'tag tag-ongoing',
  '이의 신청': 'tag tag-cancel',
};

// ---------------------------------------------------------------------------
// 월 표시 형식 변환 (예: '2026-03' → '2026년 3월')
// ---------------------------------------------------------------------------
function formatMonth(month: string): string {
  const [year, m] = month.split('-');
  return `${year}년 ${Number(m)}월`;
}

// ---------------------------------------------------------------------------
// ExchangeHistoryPage
// ---------------------------------------------------------------------------
export function ExchangeHistoryPage() {
  const navigate = useNavigate();
  const [selectedMonth, setSelectedMonth] = useState('2026-03');

  const filteredList = SETTLEMENT_LIST.filter((s) => s.month === selectedMonth);

  return (
    <PageShell>
      <Header title="정산 내역" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-4">
        {/* ---------------------------------------------------------------- */}
        {/* 안내 문구 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <div className="flex items-center gap-2">
            <Info size={16} style={{ color: 'var(--primary)', flexShrink: 0 }} />
            <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
              정산은 매월 말일 자동으로 처리됩니다
            </p>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 월 선택 드롭다운                                                 */}
        {/* ---------------------------------------------------------------- */}
        <select
          className="input-base"
          value={selectedMonth}
          onChange={(e) => setSelectedMonth(e.target.value)}
          style={{ color: 'var(--foreground)' }}
        >
          {MONTH_OPTIONS.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>

        {/* ---------------------------------------------------------------- */}
        {/* 정산 리스트                                                       */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex flex-col gap-3">
          {filteredList.length === 0 ? (
            <p
              className="py-10 text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              해당 월의 정산 내역이 없습니다
            </p>
          ) : (
            filteredList.map((item) => (
              <Card key={item.month}>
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
                      {formatMonth(item.month)} 배치
                    </p>
                    <p
                      style={{
                        fontSize: 'var(--font-caption)',
                        color: 'var(--muted-foreground)',
                        marginTop: 4,
                      }}
                    >
                      {item.amountRFL.toFixed(1)} RFL
                    </p>
                  </div>

                  {/* 우측 */}
                  <div className="flex flex-col items-end gap-2">
                    <p
                      style={{
                        fontSize: 'var(--font-h3)',
                        fontWeight: 'var(--weight-bold)',
                        color: 'var(--foreground)',
                      }}
                    >
                      {item.amountKRW.toLocaleString()}원
                    </p>
                    <span className={STATUS_TAG_CLASS[item.status]}>{item.status}</span>
                  </div>
                </div>
              </Card>
            ))
          )}
        </div>
      </div>
    </PageShell>
  );
}

export default ExchangeHistoryPage;
