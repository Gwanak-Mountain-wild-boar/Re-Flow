import api from '@/api/axios';
import { getCurrentPeriod } from '@/utils/period';

export interface PaymentRequest {
  storeUserId: number;
  amount: number; // KRW 단위
  pinCode: string;
}

export interface PaymentResponse {
  status: number;
  message: string;
  data: {
    transactionId: number;
    onchainTxHash: string;
    senderId: number;
    receiverId: number;
    transactionType: string;
    amount: number;
    period: string;
  };
}

export async function postPayment(req: PaymentRequest): Promise<PaymentResponse> {
  const idempotencyKey = crypto.randomUUID();

  const res = await api.post<PaymentResponse>(
    '/payments/pay',
    {
      storeUserId: req.storeUserId,
      amount: req.amount,
      period: getCurrentPeriod(),
      pinCode: req.pinCode,
    },
    {
      headers: { 'Idempotency-Key': idempotencyKey },
    },
  );
  return res.data;
}
