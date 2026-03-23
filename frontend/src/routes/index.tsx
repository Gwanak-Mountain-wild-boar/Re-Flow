import { BrowserRouter, Route, Routes } from 'react-router-dom';

import PrivateRoutes from './private-routes';
import RoleRoutes from './role-routes';
import { ROUTES } from '@/constants/routes';

import LandingPage from '@/pages/landing';
import LoginPage from '@/pages/login';
import BlockchainVerifyPage from '@/pages/blockchain/verify';
import SignupRolePage from '@/pages/signup/role-select';
import SignupDonorPage from '@/pages/signup/donor';
import SignupBeneficiaryPage from '@/pages/signup/beneficiary';
import SignupStorePage from '@/pages/signup/store';

import DonorHomePage from '@/pages/donor/home';
import DonorDonationPage from '@/pages/donor/donation';
import DonorDonationHistoryPage from '@/pages/donor/donation-history';

import BeneficiaryHomePage from '@/pages/beneficiary/home';
import BeneficiaryPaymentPage from '@/pages/beneficiary/payment';
import BeneficiaryHistoryPage from '@/pages/beneficiary/history';
import BeneficiaryScanPage from '@/pages/beneficiary/scan';

import StoreHomePage from '@/pages/store/home';
import StorePaymentHistoryPage from '@/pages/store/payment-history';
import StoreExchangeHistoryPage from '@/pages/store/exchange-history';
import StoreQrPage from '@/pages/store/qr';

import AdminSettlementsPage from '@/pages/admin/settlements';
import AdminDistributionPage from '@/pages/admin/distribution';
import PaySuccessPage from '@/pages/payment/pay-success';
import PayFailPage from '@/pages/payment/pay-fail';
import PendingPage from '@/pages/pending';
import SettingsPage from '@/pages/settings';

export default function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path={ROUTES.LANDING} element={<LandingPage />} />
        <Route path={ROUTES.LOGIN} element={<LoginPage />} />
        <Route path={ROUTES.BLOCKCHAIN_VERIFY} element={<BlockchainVerifyPage />} />
        <Route path={ROUTES.SIGNUP_ROLE} element={<SignupRolePage />} />
        <Route path={ROUTES.SIGNUP_DONOR} element={<SignupDonorPage />} />
        <Route path={ROUTES.SIGNUP_BENEFICIARY} element={<SignupBeneficiaryPage />} />
        <Route path={ROUTES.SIGNUP_STORE} element={<SignupStorePage />} />
        <Route path="/pay/success" element={<PaySuccessPage />} />
        <Route path="/pay/fail" element={<PayFailPage />} />

        <Route element={<PrivateRoutes />}>
          <Route path={ROUTES.PENDING} element={<PendingPage />} />
          <Route path={ROUTES.SETTINGS} element={<SettingsPage />} />

          <Route element={<RoleRoutes allowedRoles={['DONOR']} />}>
            <Route path={ROUTES.DONOR_HOME} element={<DonorHomePage />} />
            <Route path={ROUTES.DONOR_DONATION} element={<DonorDonationPage />} />
            <Route path={ROUTES.DONOR_DONATION_HISTORY} element={<DonorDonationHistoryPage />} />
          </Route>

          <Route element={<RoleRoutes allowedRoles={['BENEFICIARY']} />}>
            <Route path={ROUTES.BENEFICIARY_HOME} element={<BeneficiaryHomePage />} />
            <Route path={ROUTES.BENEFICIARY_PAYMENT} element={<BeneficiaryPaymentPage />} />
            <Route path={ROUTES.BENEFICIARY_HISTORY} element={<BeneficiaryHistoryPage />} />
            <Route path="/beneficiary/scan" element={<BeneficiaryScanPage />} />
          </Route>

          <Route element={<RoleRoutes allowedRoles={['STORE']} />}>
            <Route path={ROUTES.STORE_HOME} element={<StoreHomePage />} />
            <Route path={ROUTES.STORE_PAYMENT_HISTORY} element={<StorePaymentHistoryPage />} />
            <Route path={ROUTES.STORE_EXCHANGE_HISTORY} element={<StoreExchangeHistoryPage />} />
            <Route path="/store/qr" element={<StoreQrPage />} />
          </Route>

          <Route element={<RoleRoutes allowedRoles={['ADMIN']} />}>
            <Route path={ROUTES.ADMIN_SETTLEMENTS} element={<AdminSettlementsPage />} />
            <Route path={ROUTES.ADMIN_DISTRIBUTION} element={<AdminDistributionPage />} />
          </Route>
        </Route>
      </Routes>
    </BrowserRouter>
  );
}