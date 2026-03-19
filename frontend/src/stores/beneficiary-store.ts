import { create } from 'zustand';
import type { PaymentHistoryItem } from '@/types/payment';

interface BeneficiaryState {
  paymentHistory: PaymentHistoryItem[];
  pendingAmount: number;
  selectedStoreId: number | null;

  setPaymentHistory: (items: PaymentHistoryItem[]) => void;
  setPendingAmount: (amount: number) => void;
  setSelectedStoreId: (storeId: number | null) => void;
}

export const useBeneficiaryStore = create<BeneficiaryState>((set) => ({
  paymentHistory: [],
  pendingAmount: 0,
  selectedStoreId: null,

  setPaymentHistory: (items) => set({ paymentHistory: items }),
  setPendingAmount: (amount) => set({ pendingAmount: amount }),
  setSelectedStoreId: (storeId) => set({ selectedStoreId: storeId }),
}));