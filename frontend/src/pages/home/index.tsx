import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import Section from '@/components/section';
import StatCard from '@/components/stat-card';
import Button from '@/components/button/button';
import Card from '@/components/card';

export default function HomePage() {
  return (
    <PageShell>
      <Header title="홈" />
      <main className="page-content">
        <Section
          title="내 기부 통계"
          description="기부, 발행, 토큰 사용의 흐름을 한눈에 확인하세요."
        />

        <div className="space-y-3">
          <StatCard label="누적 기부금" value="320,000원" changeText="+12%" />
          <StatCard label="발행 TKN" value="320.000 TKN" />
        </div>

        <div className="mt-6">
          <Card>
            <p style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}>최근 기부 내역</p>
          </Card>
        </div>

        <div className="mt-6">
          <Button fullWidth size="lg">
            기부하기
          </Button>
        </div>
      </main>
    </PageShell>
  );
}