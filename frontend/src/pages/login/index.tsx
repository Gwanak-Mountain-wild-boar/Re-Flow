import { useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { login } from '@/api/auth';
import Button from '@/components/button/button';
import Header from '@/components/header';
import Input from '@/components/input';
import { ROUTES } from '@/constants/routes';
import { useAuthStore } from '@/stores/auth-store';
import type { DecodedTokenPayload, LoginErrorResponse } from '@/types/auth';
import type { UserRole } from '@/types/user';

const ROLE_HOME_ROUTES: Record<UserRole, string> = {
  DONOR: ROUTES.DONOR_HOME,
  BENEFICIARY: ROUTES.BENEFICIARY_HOME,
  STORE: ROUTES.STORE_HOME,
  ADMIN: ROUTES.ADMIN_SETTLEMENTS,
};

interface DecodedResult {
  role: UserRole | null;
  userId: number | null;
}

const decodeTokenRole = (accessToken: string): DecodedResult => {
  const [, payload] = accessToken.split('.');

  if (!payload) {
    return { role: null, userId: null };
  }

  try {
    const normalizedPayload = payload.replace(/-/g, '+').replace(/_/g, '/');
    const paddedPayload = normalizedPayload.padEnd(Math.ceil(normalizedPayload.length / 4) * 4, '=');
    const decodedPayload = atob(paddedPayload);
    const parsedPayload = JSON.parse(decodedPayload) as DecodedTokenPayload;
    const role = parsedPayload.role ?? parsedPayload.userRole ?? parsedPayload.auth;
    const userId =
      parsedPayload.id ??
      parsedPayload.userId ??
      (parsedPayload.sub ? Number(parsedPayload.sub) : null);

    const validRole =
      role === 'DONOR' || role === 'BENEFICIARY' || role === 'STORE' || role === 'ADMIN'
        ? role
        : null;

    return { role: validRole, userId: userId ?? null };
  } catch {
    return { role: null, userId: null };
  }
};

const getLoginErrorMessage = (error: unknown) => {
  if (!axios.isAxiosError<LoginErrorResponse>(error)) {
    return '로그인 중 오류가 발생했습니다.';
  }

  if (error.response?.data.message) {
    return error.response.data.message;
  }

  if (error.code === 'ERR_NETWORK') {
    return '백엔드 서버에 연결할 수 없습니다. 서버 실행 상태와 API 주소를 확인해주세요.';
  }

  return '로그인 중 오류가 발생했습니다.';
};

export default function LoginPage() {
  const navigate = useNavigate();
  const setAuth = useAuthStore((state) => state.setAuth);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage('');
    setIsSubmitting(true);

    try {
      const result = await login({ email, password });

      const accessToken = result.data?.accessToken;
      const refreshToken = result.data?.refreshToken;

      if (!accessToken) {
        setErrorMessage('액세스 토큰이 없습니다.');
        return;
      }

      const { role, userId } = decodeTokenRole(accessToken);

      if (!role) {
        setErrorMessage('사용자 역할을 확인할 수 없습니다.');
        return;
      }

      setAuth({
        accessToken,
        refreshToken: refreshToken ?? null,
        userId,
        role,
      });

      navigate(ROLE_HOME_ROUTES[role]);
    } catch (error) {
      console.error('[login page] login error:', error);
      setErrorMessage(getLoginErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="로그인" onBack={() => navigate(-1)} />

        <main className="mx-auto flex min-h-[calc(100vh-56px)] max-w-md flex-col px-6 pb-16 pt-14">
          <div className="mb-16 flex flex-col items-center gap-3">
            <div className="flex items-center gap-2" style={{ color: 'var(--primary-strong)' }}>
              <div className="flex h-10 w-10 items-center justify-center rounded-full border border-[#1f4fa3] bg-[#0d1a33] text-xl font-bold">
                R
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
                  기부와 사용 흐름을 투명하게 연결하는 플랫폼
                </span>
              </div>
            </div>
          </div>

          <form className="flex flex-1 flex-col" onSubmit={handleSubmit}>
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
                    name="email"
                    autoComplete="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    placeholder="이메일을 입력해주세요"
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
                    name="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    placeholder="비밀번호를 입력해주세요"
                    errorMessage={errorMessage || undefined}
                  />
                </div>
              </div>
            </div>

            <div className="mt-10">
              <Button type="submit" size="lg" fullWidth disabled={isSubmitting}>
                {isSubmitting ? '로그인 중...' : '로그인'}
              </Button>
            </div>

            <div className="mt-7 text-center">
              <span
                style={{
                  fontSize: 'var(--font-body)',
                  color: '#d1d6e6',
                }}
              >
                아직 계정이 없으신가요?{' '}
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
          </form>
        </main>
      </div>
    </div>
  );
}
