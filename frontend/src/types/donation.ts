export interface DonationHistoryItem {
  donationId: number;
  regionName: string;
  amount: number;
  tokenAmount: number;
  createdAt: string;
  status: string;
}

export interface DonationDetail extends DonationHistoryItem {
  donationType?: string;
}