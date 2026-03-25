import api from '@/api/axios';
import type { BaseResponse, PageResponse } from '@/types/api';
import type { DonationDetail, DonationHistoryItem } from '@/types/donation';

// ---------------------------------------------------------------------------
// 지역 기부
// ---------------------------------------------------------------------------
export interface DonateRequest {
  regionId: number;
  amount: number; // KRW 단위
}

export interface DonateResponse {
  status: number;
  message: string;
  data: {
    status: boolean;
    transactionHash: string;
    events: {
      donatedToRegion: {
        donationId: number;
        donor: string;
        regionId: number;
        amount: number;
      };
    };
    error: string | null;
  };
}

export async function postDonation(req: DonateRequest): Promise<DonateResponse> {
  const idempotencyKey = crypto.randomUUID();

  const res = await api.post<DonateResponse>(
    '/donations',
    {
      regionId: req.regionId,
      amount: String(req.amount),
    },
    {
      headers: { 'Idempotency-Key': idempotencyKey },
    },
  );
  return res.data;
}

export interface DonationHistoryParams {
  page?: number;
  size?: number;
}

export const getDonationHistory = async (params: DonationHistoryParams = {}) => {
  const response = await api.get<PageResponse<DonationHistoryItem>>('/api/donation/history', {
    params: {
      page: params.page ?? 0,
      size: params.size ?? 10,
    },
  });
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
