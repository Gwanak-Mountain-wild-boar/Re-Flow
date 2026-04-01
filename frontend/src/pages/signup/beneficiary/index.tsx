import { useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { signupBeneficiary } from '@/api/auth';
import Button from '@/components/button/button';
import Header from '@/components/header';
import { ROUTES } from '@/constants/routes';
import {
  SignupCheckbox,
  SignupFileField,
  SignupFormCard,
  SignupPageShell,
  SignupTextField,
} from '@/pages/signup/components';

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
    return '서버에 연결할 수 없습니다. 백엔드 실행 상태와 CORS 설정을 확인해주세요.';
  }

  return '회원가입 중 오류가 발생했습니다.';
};

export default function SignupBeneficiaryPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [pin, setPin] = useState('');
  const [documentFile, setDocumentFile] = useState<File | undefined>();
  const [documentName, setDocumentName] = useState('');
  const [isPrivacyAccepted, setIsPrivacyAccepted] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const trimmedEmail = email.trim();
    const trimmedName = name.trim();
    const trimmedPin = pin.trim();

    if (!trimmedEmail || !password || !trimmedName || !trimmedPin) {
      setErrorMessage('필수 항목을 모두 입력해주세요.');
      return;
    }

    if (!documentFile) {
      setErrorMessage('증빙 서류 파일을 첨부해주세요.');
      return;
    }

    if (!isPrivacyAccepted) {
      setErrorMessage('개인정보 수집 및 이용에 동의해주세요.');
      return;
    }

    const formData = new FormData();
    formData.append('email', trimmedEmail);
    formData.append('password', password);
    formData.append('name', trimmedName);
    formData.append('pin', trimmedPin);
    formData.append('document', documentFile);

    try {
      setIsSubmitting(true);
      setErrorMessage('');

      await signupBeneficiary(formData);
      navigate(ROUTES.LOGIN, { replace: true });
    } catch (error) {
      setErrorMessage(getSignupErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="수혜자 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          <form className="space-y-6" onSubmit={handleSubmit}>
            <SignupFormCard>
              <SignupTextField
                label="이메일"
                type="email"
                value={email}
                onChange={setEmail}
                placeholder="이메일 주소를 입력해주세요"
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
                label="PIN 비밀번호"
                value={pin}
                onChange={setPin}
                placeholder="6자리 PIN을 입력해주세요"
                inputMode="numeric"
                helperText={errorMessage || '결제 시 사용할 6자리 PIN을 설정해주세요.'}
              />
              <SignupFileField
                label="증빙 서류 파일"
                fileName={documentName}
                accept=".pdf,.jpg,.jpeg,.png"
                helperText="PDF, JPG, PNG 형식의 증빙 서류 파일을 첨부해주세요."
                onChange={(file) => {
                  setDocumentFile(file);
                  setDocumentName(file?.name ?? '');
                }}
              />
            </SignupFormCard>

            <SignupCheckbox
              checked={isPrivacyAccepted}
              onChange={setIsPrivacyAccepted}
              label="개인정보 수집 및 이용에 동의합니다. (필수)"
            />

            <Button type="submit" size="lg" fullWidth disabled={isSubmitting}>
              {isSubmitting ? '가입 중...' : '회원가입'}
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
