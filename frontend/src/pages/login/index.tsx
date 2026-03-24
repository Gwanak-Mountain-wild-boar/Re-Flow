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
    return '로그인 중 문제가 발생했습니다.';
  }

  if (error.response?.data.message) {
    return error.response.data.message;
  }

  if (error.code === 'ERR_NETWORK') {
    return '네트워크 연결을 확인한 뒤 다시 시도해주세요.';
  }

  return '로그인 중 문제가 발생했습니다.';
};

export default function LoginPage() {
  const navigate = useNavigate();
  const setAuth = useAuthStore((state) => state.setAuth);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setErrorMessage('');
    setIsSubmitting(true);

    try {
      const result = await login({ email, password });

      const accessToken = result.data?.accessToken;
      const refreshToken = result.data?.refreshToken;

      if (!accessToken) {
        setErrorMessage('로그인 정보를 확인할 수 없습니다.');
        return;
      }

      const { role, userId } = decodeTokenRole(accessToken);

      if (!role) {
        setErrorMessage('사용자 권한 정보를 확인할 수 없습니다.');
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

        <main className="mx-auto min-h-[calc(100vh-56px)] max-w-[430px] px-7 pb-16 pt-10">
          <div className="flex flex-col items-center">
            <div
              className="flex h-[138px] w-[138px] items-center justify-center rounded-[28px]"
              style={{
                background:
                  'radial-gradient(circle at 50% 24%, rgba(227, 244, 255, 0.96) 0%, rgba(245, 232, 239, 0.94) 54%, rgba(243, 220, 205, 0.72) 100%)',
                boxShadow: '0 18px 34px rgba(214, 147, 187, 0.16)',
              }}
            >
              <div className="text-center">
                <div
                  style={{
                    fontSize: '42px',
                    lineHeight: 1,
                    marginBottom: 10,
                  }}
                >
                  🐰
                </div>
                <div
                  style={{
                    fontSize: '29px',
                    fontWeight: 'var(--weight-bold)',
                    letterSpacing: '-0.04em',
                  }}
                  className="text-gradient"
                >
                  Re:Flow
                </div>
                <p
                  style={{
                    margin: '4px 0 0',
                    fontSize: '9px',
                    color: '#64708d',
                    fontWeight: 'var(--weight-semibold)',
                    letterSpacing: '0.08em',
                  }}
                >
                  BLOCKCHAIN SERVICE
                </p>
              </div>
            </div>
          </div>

          <form className="mt-16 flex flex-col gap-10" onSubmit={handleSubmit}>
            <div className="space-y-9">
              <div>
                <label
                  htmlFor="login-email"
                  style={{
                    display: 'block',
                    marginBottom: 14,
                    fontSize: '17px',
                    fontWeight: 'var(--weight-medium)',
                    color: 'var(--foreground)',
                  }}
                >
                  이메일
                </label>
                <div className="relative">
                  <Input
                    id="login-email"
                    type="email"
                    name="email"
                    autoComplete="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    placeholder="이메일을 입력하세요"
                    className="h-[62px] rounded-[22px] border-[var(--input-border)] pl-14 pr-5 text-[17px]"
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="login-password"
                  style={{
                    display: 'block',
                    marginBottom: 14,
                    fontSize: '17px',
                    fontWeight: 'var(--weight-medium)',
                    color: 'var(--foreground)',
                  }}
                >
                  비밀번호
                </label>
                <div className="relative">
                  <Input
                    id="login-password"
                    type="password"
                    name="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    placeholder="비밀번호를 입력하세요"
                    errorMessage={errorMessage || undefined}
                    className="h-[62px] rounded-[22px] border-[var(--input-border)] pl-14 pr-5 text-[17px]"
                  />
                </div>
              </div>
            </div>

            <div>
              <Button
                type="submit"
                size="lg"
                fullWidth
                disabled={isSubmitting}
                className="h-[72px] rounded-[24px] text-[20px] font-bold shadow-[0_16px_28px_rgba(214,147,187,0.26)]"
                style={{
                  background: 'linear-gradient(90deg, #cf8ab2 0%, #d391ba 100%)',
                }}
              >
                {isSubmitting ? '로그인 중...' : '로그인'}
              </Button>
            </div>

            <div className="text-center">
              <span style={{ fontSize: '17px', color: 'var(--muted-foreground)' }}>
                계정이 없으신가요?{' '}
              </span>
              <button
                type="button"
                onClick={() => navigate(ROUTES.SIGNUP_ROLE)}
                style={{
                  fontSize: '17px',
                  color: 'var(--primary)',
                  fontWeight: 'var(--weight-bold)',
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
