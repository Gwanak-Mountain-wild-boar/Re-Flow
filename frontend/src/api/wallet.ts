import api from '@/api/axios';
import type { BaseResponse } from '@/types/api';
import type { WalletBalance } from '@/types/wallet';

export const getWalletBalance = async () => {
  const response = await api.get<BaseResponse<WalletBalance>>('/api/wallet/balance');
  return response.data;
};