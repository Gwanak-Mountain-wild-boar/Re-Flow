import { create } from 'zustand';
import type { UserRole } from '@/types/user';

interface AuthState {
  accessToken: string | null;
  isLogin: boolean;
  role: UserRole | null;

  setAuth: (payload: { accessToken: string; role: UserRole }) => void;
  clearAuth: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  accessToken: null,
  isLogin: true, // TODO: 로그인 연동 시 false로 되돌릴 것
  role: null,

  setAuth: ({ accessToken, role }) =>
    set({
      accessToken,
      isLogin: true,
      role,
    }),

  clearAuth: () =>
    set({
      accessToken: null,
      isLogin: false,
      role: null,
    }),
}));