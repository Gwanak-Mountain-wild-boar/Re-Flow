import { useNavigate } from "react-router-dom";
import OnboardingContent from "@/components/onboarding-content";
import PageShell from "@/components/page-shell";
import Card from "@/components/card";
import Button from "@/components/button/button";
import BottomNav from "@/components/bottom-nav";
import { MOCK_MERCHANT_STATS } from "@/constants/mockData";
import { useWalletBalance } from "@/hooks/useWalletBalance";

// ---------------------------------------------------------------------------
// MerchantHomePage
// ---------------------------------------------------------------------------
export default function MerchantHomePage() {
  const navigate = useNavigate();

  const { data: walletData, isLoading, isError } = useWalletBalance();

  const stats = MOCK_MERCHANT_STATS;

  // -------------------------------------------------------------------------
  // 에러 상태
  // -------------------------------------------------------------------------
  if (isError) {
    return (
      <PageShell>
        <header
          className="sticky top-0 z-30 flex h-14 items-center justify-center px-4 backdrop-blur"
          style={{ borderBottom: '1px solid var(--border)', background: 'rgba(247, 245, 242, 0.92)' }}
        >
          <img src="/ReFlow.png" alt="Re:Flow" style={{ height: 28, objectFit: 'contain' }} />
        </header>
        <div
          className="flex flex-col items-center justify-center gap-4"
          style={{ padding: "80px 16px" }}
        >
          <p
            style={{
              fontSize: "var(--font-body)",
              color: "var(--muted-foreground)",
            }}
          >
            데이터를 불러오지 못했습니다.
          </p>
          <Button
            variant="secondary"
            size="md"
            onClick={() => window.location.reload()}
          >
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
        <header
          className="sticky top-0 z-30 flex h-14 items-center justify-center px-4 backdrop-blur"
          style={{ borderBottom: '1px solid var(--border)', background: 'rgba(247, 245, 242, 0.92)' }}
        >
          <img src="/ReFlow.png" alt="Re:Flow" style={{ height: 28, objectFit: 'contain' }} />
        </header>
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
      <header
        className="sticky top-0 z-30 flex h-14 items-center justify-center px-4 backdrop-blur"
        style={{ borderBottom: '1px solid var(--border)', background: 'rgba(247, 245, 242, 0.92)' }}
      >
        <img src="/ReFlow.png" alt="Re:Flow" style={{ height: 28, objectFit: 'contain' }} />
      </header>

      <div
        className="page-content flex flex-col gap-6"
        style={{ paddingBottom: 96 }}
      >
        {/* ---------------------------------------------------------------- */}
        {/* 통합 잔액 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card className="bg-primary-gradient shadow-primary">
          {/* 토큰 잔액 */}
          <p
            style={{
              fontSize: "var(--font-caption)",
              color: "rgba(255, 255, 255, 0.7)",
              marginBottom: 6,
            }}
          >
            토큰 잔액
          </p>
          <p
            className="text-right"
            style={{
              fontSize: "var(--font-amount-large)",
              fontWeight: "var(--weight-bold)",
              color: "var(--foreground)",
              letterSpacing: "-0.02em",
            }}
          >
            {walletData ? walletData.balanceRFL.toFixed(3) : "-"}{" "}
            <span
              style={{
                fontSize: "var(--font-h2)",
                fontWeight: "var(--weight-semibold)",
              }}
            >
              RFL
            </span>
          </p>
          <p
            className="text-right"
            style={{
              fontSize: "var(--font-caption)",
              color: "rgba(255, 255, 255, 0.6)",
              marginTop: 4,
            }}
          >
            ≈ {walletData ? walletData.balanceKRW.toLocaleString() : "-"}원
          </p>

          {/* 구분선 */}
          <div
            style={{
              borderTop: "1px solid rgba(255, 255, 255, 0.2)",
              margin: "12px 0",
            }}
          />

          {/* 오늘의 매출 / 이달의 매출 2열 */}
          <div className="grid grid-cols-2 gap-2">
            <div className="flex flex-col items-center gap-1">
              <p
                style={{
                  fontSize: "var(--font-caption)",
                  color: "rgba(255, 255, 255, 0.7)",
                }}
              >
                오늘의 매출
              </p>
              <p
                style={{
                  fontSize: "var(--font-body)",
                  fontWeight: "var(--weight-semibold)",
                  color: "var(--foreground)",
                }}
              >
                {stats.todayRFL.toFixed(3)} RFL
              </p>
            </div>
            <div className="flex flex-col items-center gap-1">
              <p
                style={{
                  fontSize: "var(--font-caption)",
                  color: "rgba(255, 255, 255, 0.7)",
                }}
              >
                이달의 매출
              </p>
              <p
                style={{
                  fontSize: "var(--font-body)",
                  fontWeight: "var(--weight-semibold)",
                  color: "var(--foreground)",
                }}
              >
                {stats.monthRFL.toFixed(3)} RFL
              </p>
            </div>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 결제 QR 생성 버튼 (Primary)                                      */}
        {/* ---------------------------------------------------------------- */}
        <Button
          variant="primary"
          size="lg"
          fullWidth
          onClick={() => navigate("/store/qr")}
        >
          결제 QR 생성
        </Button>

        {/* ---------------------------------------------------------------- */}
        {/* 정산 내역 / 결제 내역 버튼 (Secondary)                            */}
        {/* ---------------------------------------------------------------- */}
        <Button
          variant="secondary"
          size="md"
          fullWidth
          onClick={() => navigate("/store/exchange-history")}
        >
          정산 내역 조회
        </Button>

        <Button
          variant="secondary"
          size="md"
          fullWidth
          onClick={() => navigate("/store/payment-history")}
        >
          매출 내역 조회
        </Button>

        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠 영역                                             */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>

      <BottomNav role="STORE" />
    </PageShell>
  );
}
