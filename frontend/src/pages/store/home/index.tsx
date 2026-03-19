import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { LogOut, ChevronRight, Receipt } from 'lucide-react';
import OnboardingContent from '@/components/onboarding-content';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import StatCard from '@/components/stat-card';
import Section from '@/components/section';
import Button from '@/components/button/button';
import { MOCK_MERCHANT_STATS, MOCK_RECENT_PAYMENTS } from '@/constants/mockData';
import { ExchangeHistoryPage } from '@/pages/store/exchange-history';
import { PaymentHistoryPage } from '@/pages/store/payment-history';

// ---------------------------------------------------------------------------
// MerchantHomePage
// ---------------------------------------------------------------------------
export default function MerchantHomePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  // 추후 API 연동 시 isLoading / isError 상태를 서버 상태로 교체한다
  const [isLoading] = useState(false);
  const [isError] = useState(false);

  const view = searchParams.get('view');

  // view 분기 — 훅 호출 이후에 조건부 렌더링
  if (view === 'settlement') return <ExchangeHistoryPage />;
  if (view === 'payments') return <PaymentHistoryPage />;

  const stats = MOCK_MERCHANT_STATS;
  const payments = MOCK_RECENT_PAYMENTS;

  const handleLogout = () => navigate('/login');

  // -------------------------------------------------------------------------
  // 에러 상태
  // -------------------------------------------------------------------------
  if (isError) {
    return (
      <PageShell>
        <Header
          title="대시보드"
          rightSlot={
            <button type="button" onClick={handleLogout} aria-label="로그아웃">
              <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
            </button>
          }
        />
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
        <Header
          title="대시보드"
          rightSlot={
            <button type="button" onClick={handleLogout} aria-label="로그아웃">
              <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
            </button>
          }
        />
        <div className="page-content flex flex-col gap-4">
          <div className="h-28 animate-pulse rounded-2xl bg-[#1d2335]" />
          <div className="grid grid-cols-2 gap-3">
            {Array.from({ length: 2 }).map((_, i) => (
              <div key={i} className="h-20 animate-pulse rounded-2xl bg-[#1d2335]" />
            ))}
          </div>
          <div className="mt-2 flex flex-col gap-3">
            {Array.from({ length: 3 }).map((_, i) => (
              <div key={i} className="h-20 animate-pulse rounded-2xl bg-[#1d2335]" />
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
        title="대시보드"
        rightSlot={
          <button type="button" onClick={handleLogout} aria-label="로그아웃">
            <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
          </button>
        }
      />

      <div className="page-content flex flex-col gap-6">
        {/* ---------------------------------------------------------------- */}
        {/* 토큰 잔액 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card className="bg-primary-gradient shadow-primary">
          <p
            style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)', marginBottom: 6 }}
          >
            토큰 잔액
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
            style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.6)', marginTop: 4 }}
          >
            ≈ {(stats.balanceRFL * 1000).toLocaleString()}원
          </p>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* KPI 카드 영역 (2열 그리드)                                       */}
        {/* ---------------------------------------------------------------- */}
        <div className="grid grid-cols-2 gap-3">
          <StatCard label="오늘 수취" value={`${stats.todayRFL.toFixed(3)} RFL`} />
          <StatCard label="이번달 수취" value={`${stats.monthRFL.toFixed(3)} RFL`} />
        </div>

        {/* ---------------------------------------------------------------- */}
        {/* 최근 결제 내역 영역                                               */}
        {/* ---------------------------------------------------------------- */}
        <section>
          <Section
            title="최근 결제 내역"
            rightSlot={
              <button
                type="button"
                className="flex items-center gap-0.5"
                style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}
                onClick={() => navigate('/app?role=merchant&view=payments')}
              >
                전체보기
                <ChevronRight size={14} />
              </button>
            }
          />

          {payments.length === 0 ? (
            /* 빈 상태 */
            <Card>
              <div className="flex flex-col items-center gap-3 py-8 text-center">
                <Receipt size={36} style={{ color: 'var(--muted-foreground)', opacity: 0.4 }} />
                <div className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
                    아직 결제 내역이 없습니다
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-caption)',
                      color: 'var(--muted-foreground)',
                      opacity: 0.6,
                    }}
                  >
                    고객이 QR을 스캔하면 결제 내역이 표시됩니다
                  </p>
                </div>
              </div>
            </Card>
          ) : (
            <div className="flex flex-col gap-3">
              {payments.slice(0, 3).map((payment) => (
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
                        결제 수취
                      </p>
                      <p
                        style={{
                          fontSize: 'var(--font-caption)',
                          color: 'var(--muted-foreground)',
                          marginTop: 4,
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
                        color: 'var(--success)',
                        flexShrink: 0,
                      }}
                    >
                      +{payment.amountRFL.toFixed(1)} RFL
                    </p>
                  </div>
                </Card>
              ))}
            </div>
          )}

          {/* 정산 내역 바로가기 버튼 */}
          <Button
            variant="secondary"
            size="md"
            fullWidth
            className="mt-3"
            onClick={() => navigate('/app?role=merchant&view=settlement')}
          >
            <Receipt size={16} className="mr-2 shrink-0" />
            정산 내역 보기
          </Button>
        </section>

        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠 영역                                             */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>
    </PageShell>
  );
}
