import { useNavigate, useSearchParams } from "react-router-dom";
import { QrCode, Receipt } from "lucide-react";
import OnboardingContent from "@/components/onboarding-content";
import PageShell from "@/components/page-shell";
import Card from "@/components/card";
import Button from "@/components/button/button";
import BottomNav from "@/components/bottom-nav";
import { useWalletBalance } from "@/hooks/useWalletBalance";
import { PaymentHistoryPage } from "./components/payment-history";

// ---------------------------------------------------------------------------
// BeneficiaryHomePage
// ---------------------------------------------------------------------------
export default function BeneficiaryHomePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const view = searchParams.get("view");
  const { data: walletData, isLoading, isError } = useWalletBalance();

  // view 분기 — 훅 호출 이후에 조건부 렌더링
  if (view === "history") return <PaymentHistoryPage />;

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
        {/* 잔액 카드 영역                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card className="bg-primary-gradient shadow-primary">
          {/* 잔액 표시 */}
          <p
            style={{
              fontSize: "var(--font-caption)",
              color: "rgba(255, 255, 255, 0.7)",
              marginBottom: 6,
            }}
          >
            현재 잔액
          </p>
          <p
            className="text-right"
            style={{
              fontSize: "var(--font-amount-large)",
              fontWeight: "var(--weight-bold)",
              color: "#ffffff",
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

          {/* QR 결제 안내 */}
          <div
            className="mt-4 flex items-center justify-center gap-2 pt-4"
            style={{ borderTop: "1px solid rgba(255, 255, 255, 0.2)" }}
          >
            <QrCode
              size={16}
              style={{ color: "rgba(255, 255, 255, 0.7)", flexShrink: 0 }}
            />
            <p
              style={{
                fontSize: "var(--font-caption)",
                color: "rgba(255, 255, 255, 0.7)",
              }}
            >
              결제는 가맹점 QR을 휴대폰 카메라로 스캔하여 진행합니다
            </p>
          </div>
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* QR 스캔 결제 버튼 (Primary)                                      */}
        {/* ---------------------------------------------------------------- */}
        <Button
          variant="primary"
          size="lg"
          fullWidth
          onClick={() => navigate("/beneficiary/scan")}
        >
          QR 스캔으로 결제
        </Button>

        {/* ---------------------------------------------------------------- */}
        {/* 결제 내역 조회 버튼 (Secondary)                                   */}
        {/* ---------------------------------------------------------------- */}
        <Button
          variant="secondary"
          size="md"
          fullWidth
          onClick={() => navigate("/beneficiary/history")}
        >
          <Receipt size={16} className="mr-2 shrink-0" />
          결제 내역 조회
        </Button>

        {/* ---------------------------------------------------------------- */}
        {/* 공통 하단 콘텐츠 영역                                             */}
        {/* ---------------------------------------------------------------- */}
        <OnboardingContent />
      </div>

      <BottomNav role="BENEFICIARY" />
    </PageShell>
  );
}
