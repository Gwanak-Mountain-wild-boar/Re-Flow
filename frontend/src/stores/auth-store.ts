import { create } from 'zustand';
import type { UserRole } from '@/types/user';

interface AuthState {
  accessToken: string | null;
  isLogin: boolean;
  role: UserRole | null;

  setAuth: (payload: { accessToken: string; role?: UserRole | null }) => void;
  clearAuth: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  accessToken: null,
  isLogin: false,
  role: null,

  setAuth: ({ accessToken, role = null }) =>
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
