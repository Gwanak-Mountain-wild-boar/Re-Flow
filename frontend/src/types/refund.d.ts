export interface RefundRequest {
  refundTokenAmount: number;
  pinCode: string;
}

export interface RefundResponse {
  transactionId: number;
  onchainTxHash: string;
  refundTokenAmount: number;
  refundCashAmount: number;
  period: string;
  senderId: number;
  receiverId: number | null;
  transactionType: string;
}

export interface RefundApiResponse {
  status: number;
  message: string;
  data: RefundResponse;
}
