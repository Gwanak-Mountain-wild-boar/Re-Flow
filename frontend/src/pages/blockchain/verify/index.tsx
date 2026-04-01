import { useState } from 'react';
import { verifyTransaction } from '@/api/blockchain';
import Button from '@/components/button/button';
import Input from '@/components/input';
import PageShell from '@/components/page-shell';
import type { VerifyTransactionResponse } from '@/types/blockchain';

export default function BlockchainVerifyPage() {
  const [txHash, setTxHash] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [result, setResult] = useState<VerifyTransactionResponse | null>(null);

  const handleVerify = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const normalizedTxHash = txHash.trim();
    if (!normalizedTxHash) {
      setErrorMessage('tx 해시를 입력해주세요.');
      setResult(null);
      return;
    }

    try {
      setIsLoading(true);
      setErrorMessage('');

      const response = await verifyTransaction({ txHash: normalizedTxHash });

      if (!response.isSuccess) {
        setErrorMessage(response.message || '트랜잭션 검증에 실패했습니다.');
        setResult(response.data ?? null);
        return;
      }

      setResult(response.data);
    } catch {
      setErrorMessage('트랜잭션 검증 중 오류가 발생했습니다.');
      setResult(null);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <PageShell>
      <div className="page-content space-y-6">
        <section className="space-y-2">
          <h1 className="section-title">블록체인 트랜잭션 검증</h1>
          <p className="section-description">tx 해시를 입력해 해당 트랜잭션 유효성을 확인하세요.</p>
        </section>

        <form className="card-base space-y-4 p-4" onSubmit={handleVerify}>
          <Input
            label="TX Hash"
            placeholder="0x..."
            value={txHash}
            onChange={(event) => setTxHash(event.target.value)}
            helperText="검증할 트랜잭션 해시를 입력하세요."
          />

          <Button type="submit" fullWidth disabled={isLoading}>
            {isLoading ? '검증 중...' : '검증하기'}
          </Button>
        </form>

        {errorMessage && (
          <section className="card-base p-4">
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--danger)' }}>{errorMessage}</p>
          </section>
        )}

        {result && (
          <section className="card-base space-y-3 p-4">
            <h2 style={{ fontSize: 'var(--font-h3)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>검증 결과</h2>

            <div className="space-y-2">
              <ResultRow label="유효성" value={result.isValid ? '유효' : '유효하지 않음'} />
              <ResultRow label="TX Hash" value={result.txHash} />
              <ResultRow label="상태" value={result.status} />
              <ResultRow
                label="블록 번호"
                value={typeof result.blockNumber === 'number' ? String(result.blockNumber) : undefined}
              />
              <ResultRow label="블록 해시" value={result.blockHash} />
              <ResultRow label="From" value={result.from} />
              <ResultRow label="To" value={result.to} />
              <ResultRow
                label="금액"
                value={
                  typeof result.amount === 'number' || typeof result.amount === 'string'
                    ? String(result.amount)
                    : undefined
                }
              />
              <ResultRow label="네트워크" value={result.network} />
              <ResultRow label="시간" value={result.timestamp} />
              <ResultRow label="메시지" value={result.message} />
            </div>
          </section>
        )}
      </div>
    </PageShell>
  );
}

interface ResultRowProps {
  label: string;
  value?: string;
}

function ResultRow({ label, value }: ResultRowProps) {
  return (
    <div className="grid grid-cols-[96px_1fr] gap-2">
      <span style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>{label}</span>
      <span style={{ fontSize: 'var(--font-body)', color: '#ffffff' }} className="break-all">{value || '-'}</span>
    </div>
  );
}
