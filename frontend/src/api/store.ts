import api from '@/api/axios';
import type { PageResponse } from '@/types/api';
import type { StoreExchangeHistoryItem, StorePaymentHistoryItem } from '@/types/store';

interface StorePaymentHistoryEnvelope {
  status: number;
  message: string;
  data: PageResponse<StorePaymentHistoryItem>;
}

interface StoreExchangeHistoryEnvelope {
  status: number;
  message: string;
  data: PageResponse<StoreExchangeHistoryItem>;
}

export interface StorePaymentHistoryParams {
  page?: number;
  size?: number;
}

export const getStorePaymentHistory = async (params: StorePaymentHistoryParams = {}) => {
  const response = await api.get<StorePaymentHistoryEnvelope>('/api/store/history/payment', {
    params: {
      page: params.page ?? 0,
      size: params.size ?? 10,
    },
  });

  return response.data.data;
};

export interface StoreExchangeHistoryParams {
  page?: number;
  size?: number;
}

export const getStoreExchangeHistory = async (params: StoreExchangeHistoryParams = {}) => {
  const response = await api.get<StoreExchangeHistoryEnvelope>('/api/store/history/exchange', {
    params: {
      page: params.page ?? 0,
      size: params.size ?? 10,
    },
  });

  return response.data.data;
};
