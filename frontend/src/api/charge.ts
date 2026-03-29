import api from '@/api/axios';
import { getCurrentPeriod } from '@/utils/period';
import { useAuthStore } from '@/stores/auth-store';

export interface ChargeResponse {
  transactionId: number;
  transactionType: string;
  fromOwnerId: number;
  toOwnerId: number;
  walletAddress: string;
  tokenAmount: number;
  periodYyyymm: string;
  txHash: string;
  message: string;
}

export async function postCharge(amount: number): Promise<ChargeResponse> {
  const { userId } = useAuthStore.getState();
  const idempotencyKey = crypto.randomUUID();

  const res = await api.post<{ status: number; message: string; data: ChargeResponse }>(
    '/api/charge',
    {
      accountId: userId,
      amount,
      period: getCurrentPeriod(),
    },
    {
      headers: { 'Idempotency-Key': idempotencyKey },
    },
  );
  return res.data.data;
}