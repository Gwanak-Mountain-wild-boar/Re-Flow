import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { LogOut, ChevronRight, QrCode, CreditCard } from 'lucide-react';
import OnboardingContent from '@/components/onboarding-content';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import Section from '@/components/section';
import Button from '@/components/button/button';
import { MOCK_BENEFICIARY_STATS, MOCK_PAYMENTS } from '@/constants/mockData';
import { logout } from '@/api/auth';
import { useAuthStore } from '@/stores/auth-store';
import { PaymentHistoryPage } from './components/payment-history';

// ---------------------------------------------------------------------------
// BeneficiaryHomePage
// ---------------------------------------------------------------------------
export default function BeneficiaryHomePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const clearAuth = useAuthStore((state) => state.clearAuth);

  // 추후 API 연동 시 isLoading / isError 상태를 서버 상태로 교체한다
  const [isLoading] = useState(false);
  const [isError] = useState(false);

  const view = searchParams.get('view');

  // view 분기 — 훅 호출 이후에 조건부 렌더링
  if (view === 'history') return <PaymentHistoryPage />;

  const stats = MOCK_BENEFICIARY_STATS;
  const payments = MOCK_PAYMENTS;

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
          title="홈"
          rightSlot={
            <button type="button" onClick={handleLogout} aria-label="로그아웃">
              <LogOut size={20} style={{ color: 'var(--muted-foreground)' }} />
            </button>
          }
        />
        <div className="page-content flex flex-col gap-4">
          <div className="h-36 animate-pulse rounded-2xl bg-[var(--card)]" />
          <div className="mt-2 flex flex-col gap-3">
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
        {/* 잔액 카드 영역                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card className="bg-primary-gradient shadow-primary">
          {/* 잔액 표시 */}
          <p
            style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)', marginBottom: 6 }}
          >
            현재 잔액
          </p>
          <p
            style={{
              fontSize: 'var(--font-amount-large)',
              fontWeight: 'var(--weight-bold)',
              color: '#ffffff',
              letterSpacing: '-0.02em',
            }}
          >
            {stats.balanceRFL.toFixed(3)}{' '}
            <span style={{ fontSize: 'var(--font-h2)', fontWeight: 'var(--weight-semibold)' }}>
              RFL
            </span>
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.6)', marginTop: 4 }}>
            ≈ {(stats.balanceRFL * 1000).toLocaleString()}원
          </p>

          {/* QR 결제 안내 */}
          <div
            className="mt-4 pt-4 flex items-center gap-2"
            style={{ borderTop: '1px solid rgba(255, 255, 255, 0.2)' }}
          >
            <QrCode size={16} style={{ color: 'rgba(255, 255, 255, 0.7)', flexShrink: 0 }} />
            <p style={{ fontSize: 'var(--font-caption)', color: 'rgba(255, 255, 255, 0.7)' }}>
              결제는 가맹점 QR을 휴대폰 카메라로 스캔하여 진행합니다
            </p>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 최근 결제 내역 영역                                               */}
        {/* ---------------------------------------------------------------- */}
        <section>
          <Section
            title="최근 결제"
            rightSlot={
              <button
                type="button"
                className="flex items-center gap-0.5"
                style={{ fontSize: 'var(--font-caption)', color: 'var(--primary-strong)' }}
                onClick={() => navigate('/beneficiary/history')}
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
                <CreditCard size={36} style={{ color: 'var(--muted-foreground)', opacity: 0.4 }} />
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
                    가맹점 QR을 스캔하여 결제해보세요
                  </p>
                </div>
              </div>
            </Card>
          ) : (
            <div className="flex flex-col gap-3">
              {/* TODO: 카드 클릭 시 영수증 상세 화면 연결 예정 */}
              {payments.slice(0, 3).map((payment) => (
                <Card key={payment.id}>
                  <div className="flex items-start justify-between">
                    <div className="flex flex-col gap-1">
                      <p
                        style={{
                          fontSize: 'var(--font-body)',
                          fontWeight: 'var(--weight-semibold)',
                          color: 'var(--foreground)',
                        }}
                      >
                        {payment.merchant}
                      </p>
                      <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                        {payment.date}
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
                      -{payment.amountRFL.toFixed(1)} RFL
                    </p>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </section>

        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠 영역                                             */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>
    </PageShell>
  );
}
