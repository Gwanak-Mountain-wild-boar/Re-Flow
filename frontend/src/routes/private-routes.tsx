import { Navigate, Outlet } from 'react-router-dom';
// import { useAuthStore } from '@/stores/auth-store';
// import { ROUTES } from '@/constants/routes';

export default function PrivateRoutes() {
  // const isLogin = useAuthStore((state) => state.isLogin);

  // if (!isLogin) {
  //   return <Navigate to={ROUTES.LOGIN} replace />;
  // }

  return <Outlet />;
}