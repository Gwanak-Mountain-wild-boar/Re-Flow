import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Gift, RefreshCw, LogOut, ChevronRight } from 'lucide-react';
import OnboardingContent from '@/components/onboarding-content';
import { DonationDetailPage } from '@/pages/donor/donation-detail';
import { RegionWalletPage } from '@/pages/donor/donation-history';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Section from '@/components/section';
import Button from '@/components/button/button';
import Card from '@/components/card';
import StatCard from '@/components/stat-card';
import { logout } from '@/api/auth';
import { useAuthStore } from '@/stores/auth-store';
import type { DonationStatus } from '@/types/donor';
import { MOCK_DONATIONS, MOCK_DONOR_STATS } from '@/constants/mockData';
import { DonateModal } from './components/donate-modal';
import { BalanceModal } from './components/balance-modal';
import { DonorStatsPage } from './components/donor-stats';

// ---------------------------------------------------------------------------
// StatusTag — 이 페이지 전용 로컬 컴포넌트 (별도 파일 분리 없음)
// globals.css 의 .tag / .tag-done / .tag-cancel 클래스를 사용한다
// ---------------------------------------------------------------------------
const STATUS_TAG_CLASS: Record<DonationStatus, string> = {
  '기부 완료': 'tag tag-done',
  '분배 완료': 'tag tag-done',
  '기부 취소': 'tag tag-cancel',
};

function StatusTag({ status }: { status: DonationStatus }) {
  return <span className={STATUS_TAG_CLASS[status]}>{status}</span>;
}

// ---------------------------------------------------------------------------
// DonorHomePage
// ---------------------------------------------------------------------------
export default function DonorHomePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const clearAuth = useAuthStore((state) => state.clearAuth);

  // 추후 API 연동 시 isLoading / isError 상태를 서버 상태로 교체한다
  const [isLoading] = useState(false);
  const [isError] = useState(false);
  const [showDonateModal, setShowDonateModal] = useState(false);
  const [showBalanceModal, setShowBalanceModal] = useState(false);

  const view = searchParams.get('view');
  const id = searchParams.get('id') ?? '';

  // view 분기 — 훅 호출 이후에 조건부 렌더링
  if (view === 'detail') return <DonationDetailPage id={id} />;
  if (view === 'region') return <RegionWalletPage />;
  if (view === 'stats') return <DonorStatsPage />;

  const stats = MOCK_DONOR_STATS;
  const donations = MOCK_DONATIONS;

  const handleLogout = async () => {
    try {
      await logout();
    } catch {
      // Even if the server call fails, clear local auth so the user can leave safely.
    } finally {
      clearAuth();
      navigate('/login', { replace: true });
    }
  };

  // -------------------------------------------------------------------------
  // 에러 상태
  // -------------------------------------------------------------------------
  if (isError) {
    return (
      <PageShell>
        <Header
          title="홈"
          rightSlot={
            <button type="button" onClick={handleLogout} aria-label="로그아웃">
              <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
            </button>
          }
        />
        <div
          className="flex flex-col items-center justify-center gap-4 py-20 text-center"
          style={{ padding: '80px 16px' }}
        >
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
        <Header
          title="홈"
          rightSlot={
            <button type="button" onClick={handleLogout} aria-label="로그아웃">
              <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
            </button>
          }
        />
        <div className="page-content flex flex-col gap-4">
          {/* 메인 카드 스켈레톤 */}
          <div className="h-28 animate-pulse rounded-2xl bg-[var(--card)]" />
          {/* 보조 수치 카드 스켈레톤 */}
          <div className="grid grid-cols-3 gap-2">
            {Array.from({ length: 3 }).map((_, i) => (
              <div key={i} className="h-20 animate-pulse rounded-2xl bg-[var(--card)]" />
            ))}
          </div>
          {/* 기부 내역 스켈레톤 */}
          <div className="mt-4 flex flex-col gap-3">
            {Array.from({ length: 3 }).map((_, i) => (
              <div key={i} className="h-20 animate-pulse rounded-2xl bg-[var(--card)]" />
            ))}
          </div>
        </div>
      </PageShell>
    );
  }

  // -------------------------------------------------------------------------
  // 정상 렌더링
  // -------------------------------------------------------------------------
  return (
    <PageShell>
      <Header
        title="홈"
        rightSlot={
          <button type="button" onClick={handleLogout} aria-label="로그아웃">
            <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
          </button>
        }
      />

      <div className="page-content flex flex-col gap-6">
        {/* ---------------------------------------------------------------- */}
        {/* 잔액/요약 카드 영역                                               */}
        {/* ---------------------------------------------------------------- */}
        <section className="flex flex-col gap-3">
          {/* 메인 잔액 카드 */}
          <Card className="bg-primary-gradient shadow-primary">
            <p
              style={{
                fontSize: 'var(--font-caption)',
                color: 'rgba(255, 255, 255, 0.7)',
                marginBottom: 6,
              }}
            >
              현재 잔액
            </p>
            <p
              style={{
                fontSize: 'var(--font-amount-large)',
                fontWeight: 'var(--weight-bold)',
                color: 'var(--foreground)',
                letterSpacing: '-0.02em',
              }}
            >
              {stats.balanceRFL.toFixed(3)}{' '}
              <span style={{ fontSize: 'var(--font-h2)', fontWeight: 'var(--weight-semibold)' }}>
                RFL
              </span>
            </p>
            <p
              style={{
                fontSize: 'var(--font-caption)',
                color: 'rgba(255, 255, 255, 0.6)',
                marginTop: 4,
              }}
            >
              ≈ {(stats.balanceRFL * 1000).toLocaleString()}원
            </p>
          </Card>

          {/* 보조 수치 카드 3열 */}
          <div className="grid grid-cols-3 gap-2">
            <StatCard label="누적 기부" value={`${Math.round(stats.totalRFL)} RFL`} />
            <StatCard label="발행" value={`${Math.round(stats.issuedRFL)} RFL`} />
            <StatCard label="소각" value={`${Math.round(stats.burnedRFL)} RFL`} />
          </div>
        </section>

        {/* ---------------------------------------------------------------- */}
        {/* 주요 액션 버튼 영역                                               */}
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
        {/* 최근 기부 내역 영역                                               */}
        {/* ---------------------------------------------------------------- */}
        <section>
          <Section
            title="최근 기부 내역"
            rightSlot={
              <button
                type="button"
                className="flex items-center gap-0.5 mt-1"
                style={{ fontSize: 'var(--font-caption)', color: 'var(--primary-strong)' }}
                onClick={() => navigate('/donor?view=stats')}
              >
                전체보기
                <ChevronRight size={14} />
              </button>
            }
          />

          {donations.length === 0 ? (
            /* 빈 상태 */
            <Card>
              <div className="flex flex-col items-center gap-3 py-8 text-center">
                <Gift size={36} style={{ color: 'var(--muted-foreground)', opacity: 0.4 }} />
                <div className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
                    아직 기부 내역이 없습니다
                  </p>
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)', opacity: 0.6 }}>
                    첫 기부를 시작해보세요
                  </p>
                </div>
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => setShowDonateModal(true)}
                >
                  기부하기
                </Button>
              </div>
            </Card>
          ) : (
            <div className="flex flex-col gap-3">
              {donations.slice(0, 3).map((donation) => (
                <div
                  key={donation.id}
                  className="w-full"
                  role="button"
                  tabIndex={0}
                  onClick={() => navigate(`/donor?view=detail&id=${donation.id}`)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      navigate(`/donor?view=detail&id=${donation.id}`);
                    }
                  }}
                >
                  <Card interactive className="border border-[var(--border)]">
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex min-w-0 flex-1 flex-col gap-1">
                        {/* 지역명 — 카드 전체 클릭보다 우선순위가 낮으므로 stopPropagation 처리 */}
                        <button
                          type="button"
                          className="truncate text-left"
                          style={{
                            fontSize: 'var(--font-body)',
                            fontWeight: 'var(--weight-semibold)',
                            color: 'var(--foreground)',
                          }}
                          onClick={(e) => {
                            e.stopPropagation();
                            navigate('/donor?view=region');
                          }}
                        >
                          {donation.region}
                        </button>
                        <p
                          style={{
                            fontSize: 'var(--font-caption)',
                            color: 'var(--muted-foreground)',
                          }}
                        >
                          {donation.date}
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
                        <StatusTag status={donation.status} />
                      </div>
                    </div>
                  </Card>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠 영역                                             */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>

      {/* 기부하기 바텀시트 모달 */}
      {showDonateModal && <DonateModal onClose={() => setShowDonateModal(false)} />}
      {/* 잔액 환불&충전 바텀시트 모달 */}
      {showBalanceModal && <BalanceModal onClose={() => setShowBalanceModal(false)} />}
    </PageShell>
  );
}
