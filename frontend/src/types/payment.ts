export interface PaymentHistoryItem {
  id: string;
  date: string;
  merchantId: string;
  amountRFL: number;
}

export interface CreatePaymentResponse {
  paymentId: string;
  status: string;
  createdAt: string;
  expiredAt: string; // ISO 8601
}

export interface PaymentStatusResponse {
  status: 'pending' | 'completed' | 'expired';
}

/** @deprecated Use PaymentStatusResponse */
export type PaymentStatus = PaymentStatusResponse;

export interface QrPayload {
  paymentId:   string;
  storeUserId: number;
  storeName:   string;
  amount:      number;   // KRW 단위
  expiredAt:   string;   // ISO 문자열
}

export type PaymentErrorCode =
  | 'INSUFFICIENT_BALANCE'
  | 'EXPIRED_QR'
  | 'ALREADY_USED'
  | 'INVALID_TOKEN'
  | 'INVALID_PIN'
  | 'UNKNOWN';

/** @deprecated Use PaymentErrorCode */
export type PaymentErrorType =
  | 'insufficient_balance'
  | 'expired'
  | 'already_used'
  | 'invalid_token'
  | 'unknown';
