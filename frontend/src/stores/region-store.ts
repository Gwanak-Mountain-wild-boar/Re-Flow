import { create } from 'zustand';
import type { RegionDonationSummary, RegionStore } from '@/types/region';

interface RegionState {
  regionSummary: RegionDonationSummary[];
  regionStores: RegionStore[];
  selectedRegionCode: string | null;

  setRegionSummary: (items: RegionDonationSummary[]) => void;
  setRegionStores: (items: RegionStore[]) => void;
  setSelectedRegionCode: (code: string) => void;
}

export const useRegionStore = create<RegionState>((set) => ({
  regionSummary: [],
  regionStores: [],
  selectedRegionCode: null,

  setRegionSummary: (items) => set({ regionSummary: items }),
  setRegionStores: (items) => set({ regionStores: items }),
  setSelectedRegionCode: (code) => set({ selectedRegionCode: code }),
}));