import { useNavigate } from 'react-router-dom';
import Header from '@/components/header';
import { ROUTES } from '@/constants/routes';
import {
  SignupBrandMark,
  SignupPageShell,
  SignupRoleCard,
  SignupSectionTitle,
} from '@/pages/signup/components';

export default function SignupRolePage() {
  const navigate = useNavigate();

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell className="px-7 pb-16 pt-8">
          <SignupBrandMark />

          <SignupSectionTitle
            title="역할을 선택해주세요"
            description="한 계정당 하나의 역할만 선택 가능합니다"
            centered
          />

          <div className="mt-11 space-y-5">
            <SignupRoleCard
              title="기부자"
              description="기부를 통해 지역 사회에 기여하고 투명한 사용 내역을 확인합니다"
              accent="purple"
              icon="wallet"
              onClick={() => navigate(ROUTES.SIGNUP_DONOR)}
            />
            <SignupRoleCard
              title="수혜자"
              description="발급받은 바우처로 가맹점에서 결제하고 사용 내역을 관리합니다"
              accent="pink"
              icon="heart"
              onClick={() => navigate(ROUTES.SIGNUP_BENEFICIARY)}
            />
            <SignupRoleCard
              title="소상공인"
              description="가맹점을 등록하고 수혜자의 결제를 받아 정산받습니다"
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
