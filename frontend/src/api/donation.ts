import api from '@/api/axios';
import type { BaseResponse, ListResponse } from '@/types/api';
import type { DonationDetail, DonationHistoryItem } from '@/types/donation';

export const getDonationHistory = async () => {
  const response = await api.get<ListResponse<DonationHistoryItem>>('/api/donation/history');
  return response.data;
};

export const getDonationDetail = async (donationId: number) => {
  const response = await api.get<BaseResponse<DonationDetail>>(
    `/api/donation/history/${donationId}`
  );
  return response.data;
};

export const cancelDonation = async (donationId: number) => {
  const response = await api.post(`/api/donation/cancel/${donationId}`);
  return response.data;
};