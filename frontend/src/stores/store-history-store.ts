import { create } from 'zustand';

interface StoreHistoryItem {
  id: number;
  amount: number;
  createdAt: string;
  type?: string;
}

interface StoreHistoryState {
  paymentHistory: StoreHistoryItem[];
  exchangeHistory: StoreHistoryItem[];

  setPaymentHistory: (items: StoreHistoryItem[]) => void;
  setExchangeHistory: (items: StoreHistoryItem[]) => void;
}

export const useStoreHistoryStore = create<StoreHistoryState>((set) => ({
  paymentHistory: [],
  exchangeHistory: [],

  setPaymentHistory: (items) => set({ paymentHistory: items }),
  setExchangeHistory: (items) => set({ exchangeHistory: items }),
}));