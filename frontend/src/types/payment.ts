export interface PaymentHistoryItem {
  id: string;
  date: string;
  merchantId: string;
  amountRFL: number;
}

export interface CreatePaymentResponse {
  paymentId: string;
  qrToken:   string;
  expiredAt: string; // ISO 8601
}

export interface PaymentStatus {
  status: 'pending' | 'completed' | 'expired';
}

export type PaymentErrorType =
  | 'insufficient_balance'
  | 'expired'
  | 'already_used'
  | 'invalid_token'
  | 'unknown';
