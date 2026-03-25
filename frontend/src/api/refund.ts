import api from '@/api/axios';
import type { RefundApiResponse } from '@/types/refund';

export async function postRefund(
  refundTokenAmount: number,
  pinCode: string,
): Promise<RefundApiResponse> {
  const idempotencyKey = crypto.randomUUID();

  const res = await api.post<RefundApiResponse>(
    '/api/refunds',
    { refundTokenAmount, pinCode },
    { headers: { 'Idempotency-Key': idempotencyKey } },
  );

  return res.data;
}
