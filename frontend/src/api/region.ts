import api from '@/api/axios';
import type { PageResponse, ListResponse } from '@/types/api';
import type { RegionDonationSummary, RegionStore } from '@/types/region';

export interface RegionPaymentItem {
  transactionId: number;
  beneficiaryId: number;
  storeId: number;
  storeName: string;
  regionId: number;
  tokenAmount: number;
  cashAmount: number;
  period: string;
  onchainTxHash: string | null;
  createdAt: string;
}

interface RegionCodeResponse {
  regionCode: number;
}

export const getRegionPayments = async (
  regionCode: number,
  period: string,
  page = 0,
  size = 20,
) => {
  const response = await api.get<PageResponse<RegionPaymentItem>>(
    `/api/region/${regionCode}/payments`,
    {
      params: {
        period,
        page,
        size,
      },
    },
  );
  return response.data;
};

export const getRegionSummary = async (period: string) => {
  const response = await api.get<ListResponse<RegionDonationSummary>>(`/api/region/${period}`);
  return response.data;
};

export const getRegionDetail = async (regionCode: string, period: string) => {
  const response = await api.get(`/api/region/${regionCode}/${period}`);
  return response.data;
};

export const getRegionStores = async (regionCode: string) => {
  const response = await api.get<ListResponse<RegionStore>>(`/api/region/store/${regionCode}`);
  return response.data;
};

export const getRegionCodeByAddress = async (address: string) => {
  const response = await api.post<RegionCodeResponse>('/api/region/code', { address });
  return response.data;
};

export default {
  getRegionPayments,
  getRegionSummary,
  getRegionDetail,
  getRegionStores,
  getRegionCodeByAddress,
};
