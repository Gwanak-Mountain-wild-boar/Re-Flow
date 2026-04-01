export interface DonationHistoryItem {
  donationId: number;
  regionCode: number;
  regionName?: string;
  tokenAmount: number;
  createdAt: string;
  status: string;
}

export interface DonationDetail extends DonationHistoryItem {
  regionName?: string;
  amount?: number;
  donationType?: string;
}
