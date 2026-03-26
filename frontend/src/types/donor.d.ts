export type DonationStatus = '기부 완료' | '분배 완료' | '기부 취소';

export interface DonorStats {
  balanceRFL: number;
  totalRFL: number;
  issuedRFL: number;
  burnedRFL: number;
}

export interface Donation {
  id: string;
  date: string;
  region: string;
  amountRFL: number;
  status: DonationStatus;
  txHash?: string;
}

export interface TokenFlowItem {
  storeName: string;
  category: string;
  date: string;
  amount: number; // KRW 단위
  tokenAmount?: number; // token 단위 (RFL or token units)
  txHash: string;
  transactionId?: number;
  beneficiaryId?: number;
  period?: string;
  regionId?: number;
}

export interface RegionSummary {
  totalDonation: number; // 누적 기부금 (KRW)
  storeCount: number; // 참여 가맹점
  beneficiaryCount: number; // 수혜자 수
}
