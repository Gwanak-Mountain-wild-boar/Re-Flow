import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, Mail } from 'lucide-react';
import Button from '@/components/button/button';
import Header from '@/components/header';
import Input from '@/components/input';
import { ROUTES } from '@/constants/routes';

export default function LoginPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="로그인" onBack={() => navigate(-1)} />

        <main className="mx-auto flex min-h-[calc(100vh-56px)] max-w-md flex-col px-6 pb-16 pt-14">
          <div className="mb-16 flex flex-col items-center gap-3">
            <div className="flex items-center gap-2" style={{ color: 'var(--primary-strong)' }}>
              <div className="flex h-10 w-10 items-center justify-center rounded-full border border-[#1f4fa3] bg-[#0d1a33] text-xl font-bold">
                ∞
              </div>
              <div className="flex flex-col">
                <span
                  className="text-gradient"
                  style={{ fontSize: '28px', fontWeight: 'var(--weight-bold)', lineHeight: 1 }}
                >
                  Re:Flow
                </span>
                <span
                  style={{
                    marginTop: 4,
                    fontSize: '11px',
                    color: 'var(--muted-foreground)',
                    fontWeight: 'var(--weight-medium)',
                  }}
                >
                  지갑과 함께하는 투명한 순환
                </span>
              </div>
            </div>
          </div>

          <div className="flex flex-1 flex-col">
            <div className="space-y-7">
              <div>
                <div
                  style={{
                    marginBottom: 10,
                    fontSize: 'var(--font-body)',
                    fontWeight: 'var(--weight-semibold)',
                    color: '#ffffff',
                  }}
                >
                  이메일
                </div>
                <div className="relative">
                  <Input
                    type="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    placeholder="이메일을 입력하세요"
                    className={email ? '' : 'pl-20'}
                  />
                </div>
              </div>

              <div>
                <div
                  style={{
                    marginBottom: 10,
                    fontSize: 'var(--font-body)',
                    fontWeight: 'var(--weight-semibold)',
                    color: '#ffffff',
                  }}
                >
                  비밀번호
                </div>
                <div className="relative">
                  <Input
                    type="password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    placeholder="비밀번호를 입력하세요"
                    className={password ? '' : 'pl-20'}
                  />
                </div>
              </div>
            </div>

            <div className="mt-10">
              <Button type="button" size="lg" fullWidth>
                로그인
              </Button>
            </div>

            <div className="mt-7 text-center">
              <span
                style={{
                  fontSize: 'var(--font-body)',
                  color: '#d1d6e6',
                }}
              >
                계정이 없으신가요?{' '}
              </span>
              <button
                type="button"
                onClick={() => navigate(ROUTES.SIGNUP_ROLE)}
                style={{
                  fontSize: 'var(--font-body)',
                  color: 'var(--primary-strong)',
                  fontWeight: 'var(--weight-semibold)',
                }}
              >
                회원가입
              </button>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
}
