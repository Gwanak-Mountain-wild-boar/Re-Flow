import api from '@/api/axios';
import type { BaseResponse, ListResponse } from '@/types/api';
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