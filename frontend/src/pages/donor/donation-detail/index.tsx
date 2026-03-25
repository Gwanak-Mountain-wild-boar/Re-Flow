import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Card from '@/components/card';
import { getDonationDetail } from '@/api/donation';
import { verifyTransaction } from '@/api/blockchain';
import { MOCK_REGION_SUMMARY, MOCK_TOKEN_FLOW } from '@/constants/mockData';
import type { VerifyTransactionResponse } from '@/types/blockchain';
import type { TokenFlowItem, RegionSummary } from '@/types/donor';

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
      <span style={{ fontSize: 'var(--font-caption)', color: 'var(--foreground)' }} className="break-all">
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
            {item.storeName}
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            {item.category}
          </p>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{item.date}</p>
        </div>
        <p
          style={{ fontSize: 'var(--font-h3)', fontWeight: 'var(--weight-bold)', color: 'var(--danger)' }}
        >
          -{item.amount.toLocaleString()}원
        </p>
      </div>

      {/* 검증하기 버튼 */}
      <div className="mt-3 pt-3" style={{ borderTop: '1px solid var(--border)' }}>
        <button
          type="button"
          className="flex w-full items-center justify-between"
          onClick={handleVerify}
          disabled={isVerifying}
        >
          <span
            style={{
              fontSize: 'var(--font-caption)',
              fontWeight: 'var(--weight-semibold)',
              color: isVerifying ? 'var(--muted-foreground)' : 'var(--primary)',
            }}
          >
            {isVerifying ? '검증 중...' : isExpanded ? '검증 결과 접기' : '검증하기'}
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
                  value={verifyResult.amount !== undefined ? String(verifyResult.amount) : undefined}
                />
                <ResultRow label="시간" value={verifyResult.timestamp} />
                <ResultRow label="TX Hash" value={verifyResult.txHash} />
              </>
            ) : null}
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

  // TODO: API 연동 후 실제 데이터로 교체
  const regionSummary: RegionSummary = MOCK_REGION_SUMMARY;
  const tokenFlow: TokenFlowItem[] = MOCK_TOKEN_FLOW;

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
  const amountRFL = (data.tokenAmount / 1000).toFixed(3);
  const period = formatPeriod(data.createdAt);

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
          <p
            style={{
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            {regionName} 토큰 흐름
          </p>

          {/* 지역 지갑 요약 카드 */}
          <Card>
            <p
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
                marginBottom: 12,
              }}
            >
              지역 지갑 요약
            </p>
            <div className="grid grid-cols-3 gap-2">
              {[
                {
                  label: '누적 기부금',
                  value: `${(regionSummary.totalDonation / 100_000_000).toFixed(0)}억`,
                },
                { label: '참여 가맹점', value: `${regionSummary.storeCount.toLocaleString()}곳` },
                {
                  label: '수혜자 수',
                  value: `${regionSummary.beneficiaryCount.toLocaleString()}명`,
                },
              ].map((item) => (
                <div key={item.label} className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                    {item.label}
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-bold)',
                      color: 'var(--foreground)',
                    }}
                  >
                    {item.value}
                  </p>
                </div>
              ))}
            </div>
          </Card>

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
            <TokenFlowCard key={item.txHash} item={item} />
          ))}
        </div>
      </div>
    </PageShell>
  );
}

export default DonationDetailPage;
