import { useNavigate } from 'react-router-dom';
import Button from '@/components/button/button';
import OnboardingContent from '@/components/onboarding-content';


export default function OnboardingPage() {
  const navigate = useNavigate();

  return (
    <div className="min-h-[100dvh]" style={{ background: 'var(--background)' }}>
      <div className="max-w-md mx-auto px-5 py-6 pb-24">
        {/* 브랜드 뱃지 */}
        <div className="mb-6">
          <span
            className="tag tag-ongoing"
            style={{ fontSize: 'var(--font-caption)', padding: '4px 10px' }}
          >
            Re:Flow
          </span>
        </div>

        {/* 타이틀 */}
        <p
          style={{
            fontSize: 'var(--font-h1)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
            marginBottom: 16,
          }}
        >
          Re:Flow와 함께 기부가 동네 상권으로 이어집니다
        </p>

        {/* 흐름 설명 */}
        <p
          style={{
            fontSize: 'var(--font-body)',
            color: 'var(--muted-foreground)',
            marginBottom: 32,
          }}
        >
          기부 → 바우처 발행 → 가맹점 사용 → 정산·소각까지 흐름을 투명하게 확인하세요
        </p>

        {/* 공통 하단 콘텐츠 */}
        <div className="mb-6">
          <OnboardingContent />
        </div>
      </div>

      {/* Sticky CTA */}
      <div
        className="fixed bottom-0 left-0 right-0 p-4"
        style={{ background: 'var(--background)', borderTop: '1px solid var(--border)' }}
      >
        <div className="max-w-md mx-auto">
          <Button variant="primary" size="lg" fullWidth onClick={() => navigate('/login')}>
            시작하기
          </Button>
        </div>
      </div>
    </div>
  );
}
