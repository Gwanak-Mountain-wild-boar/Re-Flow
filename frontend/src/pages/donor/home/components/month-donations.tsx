import { useNavigate } from 'react-router-dom';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import { MOCK_DONATIONS } from '@/constants/mockData';
import type { DonationStatus } from '@/types/donor';

// ---------------------------------------------------------------------------
// 상태 태그
// ---------------------------------------------------------------------------
const STATUS_TAG_CLASS: Record<DonationStatus, string> = {
  '기부 완료': 'tag tag-done',
  '분배 완료': 'tag tag-done',
  '기부 취소': 'tag tag-cancel',
};

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface MonthDonationsPageProps {
  year: string;  // e.g. '2026'
  month: string; // e.g. '3월'
}

// ---------------------------------------------------------------------------
// MonthDonationsPage
// ---------------------------------------------------------------------------
export function MonthDonationsPage({ year, month }: MonthDonationsPageProps) {
  const navigate = useNavigate();

  // '3월' → 3 → '03'
  const monthNum = parseInt(month.replace('월', ''), 10);
  const monthKey = `${year}-${String(monthNum).padStart(2, '0')}`;

  const donations = MOCK_DONATIONS.filter((d) => d.date.startsWith(monthKey));

  return (
    <PageShell>
      <Header title={`${year}년 ${month} 기부 내역`} onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-3">
        {donations.length === 0 ? (
          <p
            className="py-16 text-center"
            style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
          >
            해당 월의 기부 내역이 없습니다
          </p>
        ) : (
          donations.map((donation) => (
            <button
              key={donation.id}
              type="button"
              className="w-full text-left"
              onClick={() => navigate(`/donor?view=detail&id=${donation.id}`)}
            >
              <Card interactive>
                <div className="flex items-start justify-between gap-2">
                  <div className="flex flex-col gap-1">
                    <p
                      style={{
                        fontSize: 'var(--font-body)',
                        fontWeight: 'var(--weight-semibold)',
                        color: 'var(--foreground)',
                      }}
                    >
                      {donation.region}
                    </p>
                    <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                      {donation.date}
                    </p>
                    <p style={{ fontSize: 'var(--font-micro)', color: 'var(--muted-foreground)' }}>
                      {donation.id}
                    </p>
                  </div>
                  <div className="flex shrink-0 flex-col items-end gap-2">
                    <p
                      style={{
                        fontSize: 'var(--font-h3)',
                        fontWeight: 'var(--weight-bold)',
                        color: 'var(--foreground)',
                      }}
                    >
                      {donation.amountRFL.toFixed(1)} RFL
                    </p>
                    <span className={STATUS_TAG_CLASS[donation.status]}>{donation.status}</span>
                  </div>
                </div>
              </Card>
            </button>
          ))
        )}
      </div>
    </PageShell>
  );
}
