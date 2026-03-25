import type { Donation, DonorStats, TokenFlowItem, RegionSummary } from '@/types/donor';
import type { BeneficiaryStats, Payment } from '@/types/beneficiary';
import type { MerchantStats, MerchantPayment } from '@/types/merchant';

export const MOCK_DONOR_STATS: DonorStats = {
  balanceRFL: 105.5,
  totalRFL: 320.0,
  issuedRFL: 320.0,
  burnedRFL: 214.5,
};

export const MOCK_DONATIONS: Donation[] = [
  {
    id: 'DON-240312-00821',
    date: '2026-03-12 14:20',
    region: '서울특별시 강남구',
    amountRFL: 50.0,
    status: '기부 완료',
    txHash: '0x71c9...a4f2',
  },
  {
    id: 'DON-240228-00411',
    date: '2026-02-28 09:15',
    region: '경기도 성남시 분당구',
    amountRFL: 30.0,
    status: '분배 완료',
    txHash: '0x82d1...b3e5',
  },
  {
    id: 'DON-240215-00107',
    date: '2026-02-15 21:03',
    region: '부산광역시 해운대구',
    amountRFL: 10.0,
    status: '기부 취소',
    txHash: '0x93f2...c4d6',
  },
];

export const MOCK_BENEFICIARY_STATS: BeneficiaryStats = {
  balanceRFL: 84.5,
};

export const MOCK_MERCHANT_STATS: MerchantStats = {
  balanceRFL: 342.7,
  todayRFL: 35.5,
  monthRFL: 342.7,
};

export const MOCK_RECENT_PAYMENTS: MerchantPayment[] = [
  { id: 'PAY-001', date: '2026-03-12 18:05', amountRFL: 9.5 },
  { id: 'PAY-002', date: '2026-03-12 15:30', amountRFL: 12.0 },
  { id: 'PAY-003', date: '2026-03-12 12:45', amountRFL: 5.5 },
];

export const MOCK_PAYMENTS: Payment[] = [
  { id: 'PAY-001', merchant: '강남분식', amountRFL: 12.0, date: '2026-03-12 12:30' },
  { id: 'PAY-002', merchant: '청년카페 오늘', amountRFL: 9.5, date: '2026-03-11 15:20' },
  { id: 'PAY-003', merchant: '동네서점 파랑', amountRFL: 2.0, date: '2026-03-10 11:05' },
  { id: 'PAY-004', merchant: '강남분식', amountRFL: 8.0, date: '2026-03-09 18:45' },
  { id: 'PAY-005', merchant: '청년카페 오늘', amountRFL: 5.5, date: '2026-03-08 14:20' },
];

export const MOCK_REGION_SUMMARY: RegionSummary = {
  totalDonation: 12_500_000_000,
  storeCount: 1234,
  beneficiaryCount: 4567,
};

export const MOCK_TOKEN_FLOW: TokenFlowItem[] = [
  { storeName: '맛있는 식당', category: '식음점', date: '2026-03-11 14:20', amount: 15000, txHash: '0xabc001' },
  { storeName: '편의점 GS25', category: '편의점', date: '2026-03-10 09:30', amount: 8500, txHash: '0xabc002' },
  { storeName: '문구사랑', category: '문구점', date: '2026-03-09 16:45', amount: 12000, txHash: '0xabc003' },
  { storeName: '신선마트', category: '슈퍼마켓', date: '2026-03-08 11:20', amount: 25000, txHash: '0xabc004' },
];
