export interface PaymentHistoryItem {
  id: string;
  date: string;
  merchantId: string;
  amountRFL: number;
}

export interface QrPayload {
  merchantId: string;
  amount: number;     // RFL 단위
  expiresAt: number;  // Unix timestamp (ms), Date.now() + 60000
}

export type PaymentErrorType =
  | 'insufficient_balance'
  | 'expired_qr'
  | 'already_used'
  | 'merchant_not_found'
  | 'duplicate_request'
  | 'unknown';
