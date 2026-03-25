import api from '@/api/axios';
import type { ListResponse } from '@/types/api';
import type { RegionDonationSummary, RegionStore } from '@/types/region';

interface RegionCodeResponse {
  regionCode: number;
}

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
