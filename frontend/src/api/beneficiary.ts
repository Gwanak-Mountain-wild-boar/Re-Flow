import api from '@/api/axios';
import type { PageResponse } from '@/types/api';
import type { BeneficiaryHistoryItem } from '@/types/beneficiary';

export interface BeneficiaryHistoryParams {
  page?: number;
  size?: number;
}

export const getBeneficiaryHistory = async (params: BeneficiaryHistoryParams = {}) => {
  const response = await api.get<PageResponse<BeneficiaryHistoryItem>>('/api/beneficiary/history', {
    params: {
      page: params.page ?? 0,
      size: params.size ?? 10,
    },
  });
  return response.data;
};

export const pay = async (payload: {
  storeId: number;
  amount: number;
  pin: string;
}) => {
  const response = await api.post('/api/beneficiary/pay', payload);
  return response.data;
};
