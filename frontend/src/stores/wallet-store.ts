import { create } from 'zustand';
import type { WalletBalance } from '@/types/wallet';

interface WalletState {
  wallet: WalletBalance | null;
  setWallet: (wallet: WalletBalance) => void;
  clearWallet: () => void;
}

export const useWalletStore = create<WalletState>((set) => ({
  wallet: null,

  setWallet: (wallet) => set({ wallet }),
  clearWallet: () => set({ wallet: null }),
}));