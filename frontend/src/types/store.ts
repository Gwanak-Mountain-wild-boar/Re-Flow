export interface StorePaymentHistoryItem {
  transactionId: number;
  userId: number;
  tokenAmount: number;
  createdAt: string;
}

export interface StoreExchangeHistoryItem {
  transactionId: number;
  tokenAmount: number;
  period: string;
  createdAt: string;
}
