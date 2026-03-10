import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '@/stores/auth-store';
import type { UserRole } from '@/types/user';
import { ROUTES } from '@/constants/routes';

interface RoleRoutesProps {
  allowedRoles: UserRole[];
}

export default function RoleRoutes({ allowedRoles }: RoleRoutesProps) {
  const role = useAuthStore((state) => state.role);

  if (!role || !allowedRoles.includes(role)) {
    return <Navigate to={ROUTES.LOGIN} replace />;
  }

  return <Outlet />;
}