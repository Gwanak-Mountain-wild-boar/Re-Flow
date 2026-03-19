import api from '@/api/axios';
import type { BaseResponse, ListResponse } from '@/types/api';
import type { RegionDonationSummary, RegionStore } from '@/types/region';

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