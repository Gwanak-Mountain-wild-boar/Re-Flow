import { create } from 'zustand';
import { persist, createJSONStorage } from 'zustand/middleware';
import type { UserRole } from '@/types/user';

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  userId: number | null;
  isLogin: boolean;
  role: UserRole | null;

  setAuth: (payload: {
    accessToken: string;
    refreshToken?: string | null;
    userId?: number | null;
    role?: UserRole | null;
  }) => void;
  clearAuth: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      refreshToken: null,
      userId: null,
      isLogin: false,
      role: null,

      setAuth: ({ accessToken, refreshToken = null, userId = null, role = null }) =>
        set({
          accessToken,
          refreshToken,
          userId,
          isLogin: true,
          role,
        }),

      clearAuth: () =>
        set({
          accessToken: null,
          refreshToken: null,
          userId: null,
          isLogin: false,
          role: null,
        }),
    }),
    {
      name: 'auth-storage',
      storage: createJSONStorage(() => sessionStorage),
    }
  )
);
