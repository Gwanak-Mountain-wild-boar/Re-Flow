import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '@/components/button/button';
import Header from '@/components/header';
import {
  SignupCheckbox,
  SignupFileField,
  SignupFormCard,
  SignupPageShell,
  SignupTextField,
} from '@/pages/signup/components';

export default function SignupBeneficiaryPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [pin, setPin] = useState('');
  const [documentName, setDocumentName] = useState('');
  const [isPrivacyAccepted, setIsPrivacyAccepted] = useState(false);

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="수혜자 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>

          <form className="space-y-6" onSubmit={(event) => event.preventDefault()}>
            <SignupFormCard>
              <SignupTextField label="이메일" type="email" value={email} onChange={setEmail} placeholder="이메일을 입력해주세요" />
              <SignupTextField label="비밀번호" type="password" value={password} onChange={setPassword} placeholder="비밀번호를 입력해주세요" />
              <SignupTextField label="이름" value={name} onChange={setName} placeholder="이름을 입력해주세요" />
              <SignupTextField
                label="PIN 번호"
                value={pin}
                onChange={setPin}
                placeholder="6자리 PIN을 입력해주세요"
                inputMode="numeric"
                helperText="바우처 사용 시 입력할 개인 PIN입니다"
              />
              <SignupFileField
                label="수혜 대상 증빙서류"
                fileName={documentName}
                accept=".pdf,.jpg,.jpeg,.png"
                helperText="증빙 서류는 실제 업로드 없이 파일명만 화면에 반영됩니다"
                onChange={(file) => setDocumentName(file?.name ?? '')}
              />
            </SignupFormCard>

            <SignupCheckbox
              checked={isPrivacyAccepted}
              onChange={setIsPrivacyAccepted}
              label="개인정보 수집 및 이용에 동의합니다 (필수)"
            />

            <Button type="submit" size="lg" fullWidth>
              가입하기
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
