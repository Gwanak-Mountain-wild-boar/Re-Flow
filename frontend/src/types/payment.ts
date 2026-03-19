export interface PaymentRequest {
  storeId: number;
  amount: number;
  pin: string;
}

export interface PaymentHistoryItem {
  id: number;
  storeName: string;
  amount: number;
  createdAt: string;
}