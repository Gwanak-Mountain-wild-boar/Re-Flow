import { useNavigate } from 'react-router-dom';
import Header from '@/components/header';
import { ROUTES } from '@/constants/routes';
import { SignupBrandMark, SignupPageShell, SignupRoleCard, SignupSectionTitle } from '@/pages/signup/components';

export default function SignupRolePage() {
  const navigate = useNavigate();

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          <SignupBrandMark />

          <SignupSectionTitle title="역할을 선택해주세요" description="한 계정당 하나의 역할만 선택 가능합니다" />

          <div className="space-y-5">
            <SignupRoleCard
              title="기부자"
              description="기부를 통해 지역 사회에 기여하고 투명한 사용 내역을 확인합니다"
              accent="blue"
              icon="heart"
              onClick={() => navigate(ROUTES.SIGNUP_DONOR)}
            />
            <SignupRoleCard
              title="수혜자"
              description="지급받은 바우처를 사용하고 결제 내역과 사용 현황을 관리합니다"
              accent="green"
              icon="wallet"
              onClick={() => navigate(ROUTES.SIGNUP_BENEFICIARY)}
            />
            <SignupRoleCard
              title="소상공인"
              description="가맹점을 등록하고 수혜자 결제를 받아 정산 관리를 진행합니다"
              accent="orange"
              icon="store"
              onClick={() => navigate(ROUTES.SIGNUP_STORE)}
            />
          </div>
        </SignupPageShell>
      </div>
    </div>
  );
}
