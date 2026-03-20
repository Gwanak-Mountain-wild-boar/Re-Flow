import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '@/components/button/button';
import Header from '@/components/header';
import {
  SignupFormCard,
  SignupPageShell,
  SignupTextField,
} from '@/pages/signup/components';

export default function SignupDonorPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [account, setAccount] = useState('');
  const [pin, setPin] = useState('');

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="기부자 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          <form className="space-y-6" onSubmit={(event) => event.preventDefault()}>
            <SignupFormCard>
              <SignupTextField label="이메일" type="email" value={email} onChange={setEmail} placeholder="이메일을 입력해주세요" />
              <SignupTextField label="비밀번호" type="password" value={password} onChange={setPassword} placeholder="비밀번호를 입력해주세요" />
              <SignupTextField label="이름" value={name} onChange={setName} placeholder="이름을 입력해주세요" />
              <SignupTextField
                label="계좌번호"
                value={account}
                onChange={setAccount}
                placeholder="정산 받을 계좌번호를 입력해주세요"
                helperText="예: 123123-123123123"
              />
              <SignupTextField
                label="PIN 번호"
                value={pin}
                onChange={setPin}
                placeholder="6자리 PIN을 입력해주세요"
                inputMode="numeric"
                helperText="결제 및 본인 확인에 사용할 6자리 숫자입니다"
              />
            </SignupFormCard>

            <Button type="submit" size="lg" fullWidth>
              가입하기
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
