// TODO: 실제 인증 연동 시 아래 주석을 해제하고 임시 코드를 제거할 것
// import { Navigate, Outlet } from 'react-router-dom';
// import { useAuthStore } from '@/stores/auth-store';
// import type { UserRole } from '@/types/user';
// import { ROUTES } from '@/constants/routes';
//
// interface RoleRoutesProps {
//   allowedRoles: UserRole[];
// }
//
// export default function RoleRoutes({ allowedRoles }: RoleRoutesProps) {
//   const role = useAuthStore((state) => state.role);
//
//   if (!role || !allowedRoles.includes(role)) {
//     return <Navigate to={ROUTES.LOGIN} replace />;
//   }
//
//   return <Outlet />;
// }

// --- 임시 코드 (테스트용): 역할 체크 없이 항상 통과 ---
import { Outlet } from 'react-router-dom';
import type { UserRole } from '@/types/user';

interface RoleRoutesProps {
  allowedRoles: UserRole[];
}

export default function RoleRoutes(_props: RoleRoutesProps) {
  return <Outlet />;
}