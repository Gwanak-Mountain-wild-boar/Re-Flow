import { Clock } from 'lucide-react';
import PageShell from '@/components/page-shell';

export default function PendingPage() {
  return (
    <PageShell>
      <div
        className="flex flex-col items-center justify-center gap-4 text-center"
        style={{ padding: '96px 24px' }}
      >
        <Clock size={52} style={{ color: 'var(--primary)', opacity: 0.85 }} />
        <div className="flex flex-col gap-2">
          <p
            style={{
              fontSize: 'var(--font-h2)',
              fontWeight: 'var(--weight-bold)',
              color: 'var(--foreground)',
            }}
          >
            승인 대기 중
          </p>
          <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>
            관리자 승인 후 서비스를 이용할 수 있습니다.
          </p>
          <p
            style={{
              fontSize: 'var(--font-caption)',
              color: 'var(--muted-foreground)',
              opacity: 0.7,
              marginTop: 4,
            }}
          >
            승인까지 1~2 영업일이 소요될 수 있습니다.
          </p>
        </div>
      </div>
    </PageShell>
  );
}
