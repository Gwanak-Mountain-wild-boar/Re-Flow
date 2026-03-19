import { create } from 'zustand';
import type { DonationDetail, DonationHistoryItem } from '@/types/donation';

interface DonationState {
  donationHistory: DonationHistoryItem[];
  donationDetail: DonationDetail | null;

  setDonationHistory: (items: DonationHistoryItem[]) => void;
  setDonationDetail: (item: DonationDetail | null) => void;
  clearDonationDetail: () => void;
}

export const useDonationStore = create<DonationState>((set) => ({
  donationHistory: [],
  donationDetail: null,

  setDonationHistory: (items) => set({ donationHistory: items }),
  setDonationDetail: (item) => set({ donationDetail: item }),
  clearDonationDetail: () => set({ donationDetail: null }),
}));