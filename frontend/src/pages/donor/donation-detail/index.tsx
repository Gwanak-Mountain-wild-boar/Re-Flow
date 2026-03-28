import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import { getDonationDetail } from '@/api/donation';
import { getRegionPayments } from '@/api/region';
import { verifyTransaction } from '@/api/blockchain';
import type { VerifyTransactionResponse } from '@/types/blockchain';
import type { TokenFlowItem } from '@/types/donor';

// ---------------------------------------------------------------------------
// 상태 매핑
// ---------------------------------------------------------------------------
const STATUS_LABEL: Record<string, string> = {
  COMPLETED: '기부 완료',
  PENDING: '처리 중',
  CANCELED: '기부 취소',
};

const STATUS_TAG_CLASS: Record<string, string> = {
  COMPLETED: 'tag tag-done',
  PENDING: 'tag tag-ongoing',
  CANCELED: 'tag tag-cancel',
};

// ---------------------------------------------------------------------------
// 유틸
// ---------------------------------------------------------------------------
function formatPeriod(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

function formatPeriodDisplay(period: string): string {
  const year = parseInt(period.slice(0, 4));
  const month = parseInt(period.slice(4, 6));
  const date = new Date(year, month - 2); // -1 해서 표시
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}


  // TODO: API 연동 후 GET /region/sidos/{sido}/sigungus 로 교체
function getRegionName(regionCode: number): string {
  const map: Record<number, string> = {
    11680: '서울특별시 강남구',
    11010: '서울특별시 종로구',
    11140: '서울특별시 중구',
  };
  return map[regionCode] ?? `지역 코드 ${regionCode}`;
}

// ---------------------------------------------------------------------------
// 검증 결과 행
// ---------------------------------------------------------------------------
function ResultRow({ label, value }: { label: string; value?: string }) {
  return (
    <div className="grid grid-cols-[80px_1fr] gap-2">
      <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{label}</span>
      <span
        style={{
          fontSize: 'var(--font-caption)',
          color: 'var(--foreground)',
          overflowWrap: 'anywhere',
          wordBreak: 'break-all',
        }}
        className="break-all"
      >
        {value || '-'}
      </span>
    </div>
  );
}

// ---------------------------------------------------------------------------
// 결제 내역 카드 (검증 포함)
// ---------------------------------------------------------------------------
function TokenFlowCard({ item }: { item: TokenFlowItem }) {
  const [isVerifying, setIsVerifying] = useState(false);
  const [isExpanded, setIsExpanded] = useState(false);
  const [verifyResult, setVerifyResult] = useState<VerifyTransactionResponse | null>(null);
  const [verifyError, setVerifyError] = useState('');

  const handleVerify = async () => {
    // 이미 로드된 결과면 접기/펼치기만
    if (verifyResult || verifyError) {
      setIsExpanded((prev) => !prev);
      return;
    }

    setIsVerifying(true);
    setVerifyError('');
    try {
      const res = await verifyTransaction({ txHash: item.txHash });
      if (!res.isSuccess) {
        setVerifyError(res.message || '검증에 실패했습니다.');
      } else {
        setVerifyResult(res.data ?? null);
      }
    } catch {
      setVerifyError('검증 중 오류가 발생했습니다.');
    } finally {
      setIsVerifying(false);
      setIsExpanded(true);
    }
  };

  return (
    <Card>
      {/* 카드 상단: 가맹점 정보 + 금액 */}
      <div className="flex items-start justify-between">
        <div className="flex flex-col gap-0.5">
          <p
            style={{
              fontSize: 'var(--font-body)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            <span style={{ overflowWrap: 'anywhere', wordBreak: 'break-all' }}>{item.storeName}</span>
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {item.category}
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{item.date}</p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {item.period ? `기간: ${item.period}` : ''}
          </p>
        </div>
        <div className="flex flex-col items-end">
          <p
            style={{ fontSize: 'var(--font-h3)', fontWeight: 'var(--weight-bold)', color: 'var(--danger)' }}
          >
            {item.amount.toLocaleString()}원
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {item.tokenAmount !== undefined ? `${(item.tokenAmount / 1000).toFixed(3)} RFL` : ''}
          </p>
        </div>
      </div>

      {/* 검증하기 버튼 */}
      <div className="mt-3 pt-3" style={{ borderTop: '1px solid var(--border)' }}>
        <button
          type="button"
          className="flex w-full items-center justify-between"
          onClick={handleVerify}
          disabled={isVerifying || !item.txHash}
        >
          <span
            style={{
              fontSize: 'var(--font-caption)',
              fontWeight: 'var(--weight-semibold)',
              color: isVerifying ? 'var(--muted-foreground)' : 'var(--primary)',
            }}
          >
            {isVerifying ? '검증 중...' : isExpanded ? '검증 결과 접기' : item.txHash ? '검증하기' : 'TX 없음'}
          </span>
          <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {isExpanded ? '▲' : '▼'}
          </span>
        </button>

        {/* 검증 결과 확장 영역 */}
        {isExpanded && (
          <div
            className="mt-3 pt-3 flex flex-col gap-2"
            style={{ borderTop: '1px solid var(--border)' }}
          >
            {verifyError ? (
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--danger)' }}>{verifyError}</p>
            ) : verifyResult ? (
              <>
                <ResultRow
                  label="유효성"
                  value={verifyResult.isValid ? '✓ 유효' : '✕ 유효하지 않음'}
                />
                <ResultRow label="상태" value={verifyResult.status} />
                <ResultRow
                  label="블록"
                  value={
                    verifyResult.blockNumber !== undefined ? String(verifyResult.blockNumber) : undefined
                  }
                />
                <ResultRow label="From" value={verifyResult.from} />
                <ResultRow label="To" value={verifyResult.to} />
                <ResultRow
                  label="금액"
                  value={
                    verifyResult.amount !== undefined
                      ? `${(verifyResult.amount / 1000).toFixed(3)} RFL`
                      : item.amount !== undefined
                      ? `${(item.amount / 1000).toFixed(3)} RFL`
                      : undefined
                  }
                />
                <ResultRow label="시간" value={verifyResult.timestamp ?? item.date} />
                <ResultRow label="TX Hash" value={verifyResult.txHash} />
              </>
            ) : null}
            {/* Show payment metadata even if verifyResult not yet present */}
            {!verifyResult && !verifyError && (
              <>
                <ResultRow label="트랜잭션 ID" value={item.transactionId ? String(item.transactionId) : '-'} />
                <ResultRow label="수혜자 ID" value={item.beneficiaryId ? String(item.beneficiaryId) : '-'} />
                <ResultRow label="기간" value={item.period ?? '-'} />
                <ResultRow
                  label="On-chain TX"
                  value={item.txHash ? item.txHash : '-'}
                />
              </>
            )}
          </div>
        )}
      </div>
    </Card>
  );
}

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface DonationDetailPageProps {
  id: string;
}

// ---------------------------------------------------------------------------
// DonationDetailPage
// ---------------------------------------------------------------------------
export function DonationDetailPage({ id }: DonationDetailPageProps) {
  const navigate = useNavigate();
  const donationId = Number(id);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['donationDetail', donationId],
    queryFn: () => getDonationDetail(donationId),
    enabled: Number.isFinite(donationId) && donationId > 0,
  });

  // 실제 API로 결제 내역을 불러옵니다.
  const donationPeriod = data?.createdAt ? formatPeriod(data.createdAt).replace('-', '') : ''; // YYYYMM

  const { data: paymentsPage } = useQuery({
    queryKey: ['regionPayments', data?.regionCode, donationPeriod],
    queryFn: () => getRegionPayments(data!.regionCode, donationPeriod, 0, 20),
    enabled: !!data && !!data.regionCode,
  });

  

  const extractPaymentsItems = (page: any) => {
    if (!page) return [];
    if (Array.isArray(page.items)) return page.items;
    if (page.data && Array.isArray(page.data.items)) return page.data.items;
    return [];
  };

  const paymentsItems = extractPaymentsItems(paymentsPage);

  const tokenFlow: TokenFlowItem[] = (paymentsItems ?? []).map((p: any) => ({
    storeName: p.storeName,
    category: '',
    date: new Date(p.createdAt).toLocaleString(),
    amount: p.cashAmount,
    tokenAmount: p.tokenAmount,
    txHash: p.onchainTxHash ?? '',
    transactionId: p.transactionId,
    beneficiaryId: p.beneficiaryId,
    period: p.period,
    regionId: p.regionId,
  }));

  

  if (!Number.isFinite(donationId) || donationId <= 0) {
    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content">
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>
              올바르지 않은 기부 ID입니다.
            </p>
          </Card>
        </div>
      </PageShell>
    );
  }

  if (isLoading) {
    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content flex flex-col gap-4">
          <div className="h-40 animate-pulse rounded-2xl bg-[var(--card)]" />
          <div className="h-24 animate-pulse rounded-2xl bg-[var(--card)]" />
        </div>
      </PageShell>
    );
  }

  if (isError || !data) {
    const message =
      error instanceof Error ? error.message : '기부 상세 정보를 불러오지 못했습니다.';
    return (
      <PageShell>
        <Header title="기부 상세" onBack={() => navigate(-1)} />
        <div className="page-content">
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>{message}</p>
          </Card>
        </div>
      </PageShell>
    );
  }

  const statusLabel = STATUS_LABEL[data.status] ?? data.status;
  const statusClass = STATUS_TAG_CLASS[data.status] ?? 'tag';
  const regionName = data.regionName ?? getRegionName(data.regionCode);
  const amountRFL = Number.isFinite(data.tokenAmount)
    ? data.tokenAmount.toLocaleString()
    : String(data.tokenAmount ?? '-');
  const period = donationPeriod ? formatPeriodDisplay(donationPeriod) : formatPeriod(data.createdAt);
  

  return (
    <PageShell>
      <Header title="기부 상세" onBack={() => navigate(-1)} />

      <div className="page-content flex flex-col gap-6">
        {/* ---------------------------------------------------------------- */}
        {/* 기부 내역 카드                                                    */}
        {/* ---------------------------------------------------------------- */}
        <Card>
          <div className="mb-3 flex items-center justify-between">
            <p
              style={{
                fontSize: 'var(--font-h3)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              기부 내역
            </p>
            <span className={statusClass}>{statusLabel}</span>
          </div>

          {[
            { label: '기부 지역', value: regionName },
            { label: '기부 금액', value: `${amountRFL} RFL` },
            { label: '기부 기간', value: period },
            { label: '기부 ID', value: String(data.donationId) },
          ].map((row, idx, arr) => (
            <div
              key={row.label}
              className="flex items-center justify-between py-3"
              style={idx < arr.length - 1 ? { borderBottom: '1px solid var(--border)' } : undefined}
            >
              <span style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                {row.label}
              </span>
              <span
                style={{
                  fontSize: 'var(--font-body)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                }}
              >
                {row.value}
              </span>
            </div>
          ))}
        </Card>

        {/* ---------------------------------------------------------------- */}
        {/* 토큰 흐름 섹션                                                   */}
        {/* ---------------------------------------------------------------- */}
        <div className="flex flex-col gap-3">

          {/* 지역 지갑 요약 카드 제거 - 화면에서 숨김, 결제 내역만 표시합니다. */}

          {paymentsItems && paymentsItems.length > 0 ? (
            <>
              {/* 결제 내역 헤더 */}
              <div className="flex items-center justify-between">
                <p
                  style={{
                    fontSize: 'var(--font-body)',
                    fontWeight: 'var(--weight-semibold)',
                    color: 'var(--foreground)',
                  }}
                >
                  결제 내역
                </p>
                <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                  사용 지역 수혜자가 가맹점에서 결제한 내역입니다.
                </p>
              </div>

              {/* 결제 내역 카드 리스트 */}
              {tokenFlow.map((item) => (
                <TokenFlowCard key={item.txHash || String(item.transactionId)} item={item} />
              ))}
            </>
          ) : (
            <p
              className="py-10 text-center"
              style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
            >
              아직 수혜자의 결제 내역이 없습니다.
            </p>
          )}
        </div>
      </div>
    </PageShell>
  );
}

export default DonationDetailPage;
