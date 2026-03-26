import { useNavigate } from 'react-router-dom';
import Button from '@/components/button/button';
import OnboardingContent from '@/components/onboarding-content';
import { ROUTES } from '@/constants/routes';

export default function OnboardingPage() {
  const navigate = useNavigate();

  return (
    <div className="min-h-[100dvh]" style={{ background: 'var(--background)' }}>
      <header
        className="sticky top-0 z-30"
        style={{
          background: 'rgba(247, 245, 242, 0.94)',
          borderBottom: '1px solid var(--border)',
          boxShadow: '0 2px 10px rgba(31, 36, 51, 0.05)',
          backdropFilter: 'blur(16px)',
        }}
      >
        <div className="mx-auto flex max-w-[430px] items-center justify-between px-5 py-4">
          <div
            className="flex h-12 w-12 items-center justify-center overflow-hidden rounded-2xl"
            style={{
              background:
                'radial-gradient(circle at 30% 30%, rgba(255,255,255,0.95) 0%, rgba(232,211,228,0.9) 58%, rgba(214,147,187,0.58) 100%)',
              boxShadow: '0 8px 18px rgba(214, 147, 187, 0.16)',
            }}
            aria-label="Re:Flow logo"
          >
            <span
              className="text-[11px] font-bold tracking-[-0.03em]"
              style={{
                background: 'linear-gradient(90deg, var(--primary) 0%, var(--primary-strong) 100%)',
                WebkitBackgroundClip: 'text',
                WebkitTextFillColor: 'transparent',
              }}
            >
              Re:Flow
            </span>
          </div>

          <button
            type="button"
            onClick={() => navigate(ROUTES.LOGIN)}
            className="text-lg font-bold transition hover:opacity-80"
            style={{ color: 'var(--primary)' }}
          >
            로그인
          </button>
        </div>
      </header>

      <main className="mx-auto flex max-w-[430px] flex-col gap-7 px-5 py-8 pb-12">
        <section
          className="rounded-[34px] px-5 py-8 text-center"
          style={{
            background:
              'linear-gradient(135deg, rgba(243, 231, 241, 0.95) 0%, rgba(245, 243, 250, 0.9) 48%, rgba(246, 235, 225, 0.96) 100%)',
            border: '1px solid rgba(225, 194, 215, 0.9)',
            boxShadow: '0 10px 28px rgba(176, 170, 191, 0.12)',
          }}
        >
          <h1
            style={{
              fontSize: '40px',
              lineHeight: 1.06,
              letterSpacing: '-0.05em',
              fontWeight: 'var(--weight-bold)',
              color: 'var(--foreground)',
              margin: 0,
            }}
          >
            <span className="text-gradient">Re:Flow와 함께</span>
            <br />
            기부가
            <br />
            동네 상권으로
            <br/>
            이어집니다
          </h1>

          <div
            className="mx-auto mt-8 rounded-[24px] px-5 py-7"
            style={{
              maxWidth: 330,
              background: 'rgba(255, 255, 255, 0.9)',
              boxShadow: '0 10px 24px rgba(182, 177, 194, 0.12)',
            }}
          >
            <p
              style={{
                margin: 0,
                color: '#667392',
                fontSize: '15px',
                lineHeight: 1.8,
                letterSpacing: '-0.02em',
              }}
            >
              기부{' '}
              <span style={{ whiteSpace: 'nowrap' }}>→ 토큰 발행</span>{' '}
              <span style={{ whiteSpace: 'nowrap' }}>→ 가맹점 사용</span>{' '}
              <span style={{ whiteSpace: 'nowrap' }}>→ 정산·소각까지</span>
            </p>
            <p
              style={{
                margin: '6px 0 0',
                color: 'var(--primary)',
                fontSize: '15px',
                lineHeight: 1.6,
                fontWeight: 'var(--weight-bold)',
              }}
            >
              흐름을 투명하게 확인하세요
            </p>
          </div>
        </section>

        <OnboardingContent />

        <div className="pb-4">
          <Button variant="primary" size="lg" fullWidth onClick={() => navigate(ROUTES.LOGIN)}>
            로그인하고 시작하기
          </Button>
        </div>
      </main>
    </div>
  );
}
