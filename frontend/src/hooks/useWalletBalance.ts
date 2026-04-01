import { useQuery } from '@tanstack/react-query';
import api from '@/api/axios';
import { useAuthStore } from '@/stores/auth-store'; // enabled 조건 체크용

interface WalletBalanceResponse {
  status: 'ACTIVATED' | 'DELETED';
  balance: number; // 원화 단위 (KRW)
}

export interface WalletBalanceResult {
  balanceKRW: number; // 원화 그대로
  balanceRFL: number; // KRW / 1000
}

export function useWalletBalance() {
  const accessToken = useAuthStore((s) => s.accessToken);

  return useQuery<WalletBalanceResult>({
    queryKey: ['walletBalance'],
    queryFn: async () => {
      const res = await api.get<WalletBalanceResponse>('/api/wallet/balance');

      if (res.data.status !== 'ACTIVATED') {
        throw new Error('WALLET_NOT_ACTIVATED');
      }

      return {
        balanceKRW: res.data.balance,
        balanceRFL: res.data.balance / 1000,
      };
    },
    enabled: !!accessToken,
    staleTime: 30_000,
  });
}
