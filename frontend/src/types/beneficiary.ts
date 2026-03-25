export interface BeneficiaryStats {
  balanceRFL: number;
}

export interface BeneficiaryHistoryItem {
  transactionId: number;
  storeName: string;
  tokenAmount: number;
  createdAt: string;
}

export interface Payment {
  id: string;
  merchant: string;
  amountRFL: number;
  date: string;
}
