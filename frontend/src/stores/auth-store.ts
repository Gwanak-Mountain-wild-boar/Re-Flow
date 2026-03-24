import { create } from 'zustand';
import type { UserRole } from '@/types/user';

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  isLogin: boolean;
  role: UserRole | null;

  setAuth: (payload: { accessToken: string; refreshToken?: string | null; role?: UserRole | null }) => void;
  clearAuth: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  accessToken: null,
  refreshToken: null,
  isLogin: false,
  role: null,

  setAuth: ({ accessToken, refreshToken = null, role = null }) =>
    set({
      accessToken,
      refreshToken,
      isLogin: true,
      role,
    }),

  clearAuth: () =>
    set({
      accessToken: null,
      refreshToken: null,
      isLogin: false,
      role: null,
    }),
}));
