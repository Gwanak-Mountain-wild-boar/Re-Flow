import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Gift, RefreshCw } from 'lucide-react';
import OnboardingContent from '@/components/onboarding-content';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Button from '@/components/button/button';
import BottomNav from '@/components/bottom-nav';
import { MOCK_DONOR_STATS } from '@/constants/mockData';
import { useWalletBalance } from '@/hooks/useWalletBalance';
import { DonateModal } from './components/donate-modal';
import { BalanceModal } from './components/balance-modal';
import { DonorStatsPage } from './components/donor-stats';
import { MonthDonationsPage } from './components/month-donations';
import { DonationDetailPage } from '@/pages/donor/donation-detail';

// ---------------------------------------------------------------------------
// DonorHomePage
// ---------------------------------------------------------------------------
export default function DonorHomePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [showDonateModal, setShowDonateModal] = useState(false);
  const [showBalanceModal, setShowBalanceModal] = useState(false);

  const view = searchParams.get('view');
  const id = searchParams.get('id') ?? '';
  const year = searchParams.get('year') ?? '';
  const month = searchParams.get('month') ?? '';

  const { data: walletData, isLoading, isError } = useWalletBalance();

  // view 분기 — 훅 호출 이후에 조건부 렌더링
  if (view === 'stats') return <DonorStatsPage />;
  if (view === 'month') return <MonthDonationsPage year={year} month={month} />;
  if (view === 'detail') return <DonationDetailPage id={id} />;

  const stats = MOCK_DONOR_STATS;

  // -------------------------------------------------------------------------
  // 에러 상태
  // -------------------------------------------------------------------------
  if (isError) {
    return (
      <PageShell>
        <Header title="홈" />
        <div className="flex flex-col items-center justify-center gap-4" style={{ padding: '80px 16px' }}>
          <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
            데이터를 불러오지 못했습니다.
          </p>
          <Button variant="secondary" size="md" onClick={() => window.location.reload()}>
            다시 시도
          </Button>
        </div>
      </PageShell>
    );
  }

  // -------------------------------------------------------------------------
  // 로딩 상태
  // -------------------------------------------------------------------------
  if (isLoading) {
    return (
      <PageShell>
        <Header title="홈" />
        <div className="page-content flex flex-col gap-4">
          <div className="h-36 animate-pulse rounded-2xl bg-[var(--card)]" />
          <div className="h-14 animate-pulse rounded-2xl bg-[var(--card)]" />
          <div className="h-14 animate-pulse rounded-2xl bg-[var(--card)]" />
        </div>
      </PageShell>
    );
  }

  // -------------------------------------------------------------------------
  // 정상 렌더링
  // -------------------------------------------------------------------------
  return (
    <PageShell>
      <Header title="홈" />

      <div className="page-content flex flex-col gap-6" style={{ paddingBottom: 96 }}>
        {/* ---------------------------------------------------------------- */}
        {/* 내 기부 통계 카드                                                 */}
        {/* ---------------------------------------------------------------- */}
        <Card className="bg-primary-gradient shadow-primary">
          {/* 상단: 3열 통계 */}
          <div className="grid grid-cols-3 gap-1">
            <div className="flex flex-col items-center gap-1">
              <p
                style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)' }}
              >
                발행
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-bold)',
                  color: 'var(--foreground)',
                  whiteSpace: 'nowrap',
                }}
              >
                {Math.round(stats.issuedRFL)} RFL
              </p>
            </div>
            <div className="flex flex-col items-center gap-1">
              <p
                style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)' }}
              >
                사용 완료
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-bold)',
                  color: 'var(--foreground)',
                  whiteSpace: 'nowrap',
                }}
              >
                {Math.round(stats.burnedRFL)} RFL
              </p>
            </div>
            <div className="flex flex-col items-center gap-1">
              <p
                style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)' }}
              >
                잔액
              </p>
              <p
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-bold)',
                  color: 'var(--foreground)',
                  whiteSpace: 'nowrap',
                }}
              >
                {walletData ? walletData.balanceRFL.toFixed(3) : '-'} RFL
              </p>
            </div>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 액션 버튼 2열                                                     */}
        {/* ---------------------------------------------------------------- */}
        <div className="grid grid-cols-2 gap-3">
          <Button
            variant="primary"
            size="lg"
            fullWidth
            onClick={() => setShowDonateModal(true)}
          >
            <Gift size={16} className="mr-2 shrink-0" />
            기부하기
          </Button>
          <Button
            variant="secondary"
            size="lg"
            fullWidth
            onClick={() => setShowBalanceModal(true)}
          >
            <RefreshCw size={16} className="mr-2 shrink-0" />
            잔액 환불&amp;충전
          </Button>
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* 내 기부 통계 버튼                                                 */}
        {/* ---------------------------------------------------------------- */}
        <button
          type="button"
          className="flex w-full items-center justify-center"
          style={{
            border: '1px solid var(--border)',
            background: 'var(--card)',
            borderRadius: 'var(--radius-button)',
            height: 56,
          }}
          onClick={() => navigate('/donor?view=stats')}
        >
          <span
            style={{
              fontSize: 'var(--font-button)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            내 기부 내역 보기
          </span>
        </button>
        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠                                                  */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>

      <BottomNav role="DONOR" />

      {/* 기부하기 바텀시트 모달 */}
      {showDonateModal && <DonateModal onClose={() => setShowDonateModal(false)} />}
      {/* 잔액 환불&충전 바텀시트 모달 */}
      {showBalanceModal && (
        <BalanceModal
          onClose={() => setShowBalanceModal(false)}
          balanceRFL={walletData?.balanceRFL ?? 0}
          balanceKRW={walletData?.balanceKRW ?? 0}
        />
      )}
    </PageShell>
  );
}
