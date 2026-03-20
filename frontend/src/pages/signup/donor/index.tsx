import { useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { signupDonor } from '@/api/auth';
import Button from '@/components/button/button';
import Header from '@/components/header';
import { ROUTES } from '@/constants/routes';
import {
  SignupFormCard,
  SignupPageShell,
  SignupTextField,
} from '@/pages/signup/components';
import { useAuthStore } from '@/stores/auth-store';

interface SignupErrorResponse {
  isSuccess?: boolean;
  message?: string;
}

const getSignupErrorMessage = (error: unknown) => {
  if (!axios.isAxiosError<SignupErrorResponse>(error)) {
    return '회원가입 중 오류가 발생했습니다.';
  }

  if (error.response?.data.message) {
    return error.response.data.message;
  }

  if (error.code === 'ERR_NETWORK') {
    return '서버에 연결할 수 없습니다. 백엔드 실행 상태를 확인해주세요.';
  }

  return '회원가입 중 오류가 발생했습니다.';
};

export default function SignupDonorPage() {
  const navigate = useNavigate();
  const setAuth = useAuthStore((state) => state.setAuth);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [account, setAccount] = useState('');
  const [pin, setPin] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const trimmedEmail = email.trim();
    const trimmedName = name.trim();
    const trimmedAccount = account.trim();
    const trimmedPin = pin.trim();

    if (!trimmedEmail || !password || !trimmedName || !trimmedAccount || !trimmedPin) {
      setErrorMessage('모든 항목을 입력해주세요.');
      return;
    }

    try {
      setIsSubmitting(true);
      setErrorMessage('');

      const response = await signupDonor({
        email: trimmedEmail,
        password,
        name: trimmedName,
        account: trimmedAccount,
        pin: trimmedPin,
      });

      setAuth({
        accessToken: response.result.accessToken,
        role: 'DONOR',
      });

      navigate(ROUTES.DONOR_HOME, { replace: true });
    } catch (error) {
      setErrorMessage(getSignupErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="기부자 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          

          <form className="space-y-6" onSubmit={handleSubmit}>
            <SignupFormCard>
              <SignupTextField
                label="이메일"
                type="email"
                value={email}
                onChange={setEmail}
                placeholder="이메일을 입력해주세요"
              />
              <SignupTextField
                label="비밀번호"
                type="password"
                value={password}
                onChange={setPassword}
                placeholder="비밀번호를 입력해주세요"
              />
              <SignupTextField
                label="이름"
                value={name}
                onChange={setName}
                placeholder="이름을 입력해주세요"
              />
              <SignupTextField
                label="계좌번호"
                value={account}
                onChange={setAccount}
                placeholder="계좌번호를 입력해주세요"
                helperText="예: 123123-123123123"
              />
              <SignupTextField
                label="PIN 번호"
                value={pin}
                onChange={setPin}
                placeholder="6자리 PIN을 입력해주세요"
                inputMode="numeric"
                helperText={errorMessage || '결제 및 본인 확인에 사용할 PIN입니다'}
              />
            </SignupFormCard>

            <Button type="submit" size="lg" fullWidth disabled={isSubmitting}>
              {isSubmitting ? '가입 중...' : '가입하기'}
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
