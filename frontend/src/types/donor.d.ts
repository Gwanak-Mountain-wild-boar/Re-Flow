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
