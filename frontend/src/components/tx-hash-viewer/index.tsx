import { useState } from 'react';
import Card from '@/components/card';
import Button from '@/components/button/button';

interface TxHashViewerProps {
  txHash: string;
}

export function TxHashViewer({ txHash }: TxHashViewerProps) {
  const [show, setShow] = useState(false);
  const explorerUrl = `${import.meta.env.VITE_EXPLORER_URL}/tx/${txHash}`;

  const handleCopy = () => {
    navigator.clipboard.writeText(txHash);
    alert('복사되었습니다.');
  };

  return (
    <Card>
      <button
        type="button"
        className="flex w-full items-center justify-between"
        onClick={() => setShow((prev) => !prev)}
      >
        <span
          style={{
            fontSize: 'var(--font-body)',
            fontWeight: 'var(--weight-semibold)',
            color: 'var(--foreground)',
          }}
        >
          검증 정보 보기
        </span>
        <span style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
          {show ? '접기' : '펼치기'}
        </span>
      </button>

      {show && (
        <div
          className="mt-3 flex flex-col gap-2 pt-3"
          style={{ borderTop: '1px solid var(--border)' }}
        >
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            txHash
          </p>
          <p
            style={{
              fontFamily: 'monospace',
              fontSize: 'var(--font-caption)',
              color: 'var(--foreground)',
              wordBreak: 'break-all',
            }}
          >
            {txHash}
          </p>
          <div className="mt-1 flex gap-2">
            <Button variant="secondary" size="sm" onClick={handleCopy}>
              복사
            </Button>
            <Button
              variant="secondary"
              size="sm"
              onClick={() => window.open(explorerUrl, '_blank')}
            >
              Explorer에서 보기
            </Button>
          </div>
        </div>
      )}
    </Card>
  );
}
