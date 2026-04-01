export const ROUTES = {
  LANDING: '/',
  LOGIN: '/login',
  BLOCKCHAIN_VERIFY: '/blockchain/verify',

  SIGNUP_ROLE: '/signup',
  SIGNUP_DONOR: '/signup/donor',
  SIGNUP_BENEFICIARY: '/signup/beneficiary',
  SIGNUP_STORE: '/signup/store',

  DONOR_HOME: '/donor',
  DONOR_DONATION: '/donor/donation',
  DONOR_DONATION_HISTORY: '/donor/history',
  DONOR_DONATION_DETAIL: '/donor/history/:donationId',

  BENEFICIARY_HOME: '/beneficiary',
  BENEFICIARY_PAYMENT: '/beneficiary/payment',
  BENEFICIARY_PIN: '/beneficiary/pin',
  BENEFICIARY_PAYMENT_COMPLETE: '/beneficiary/payment/complete',
  BENEFICIARY_HISTORY: '/beneficiary/history',

  STORE_HOME: '/store',
  STORE_PAYMENT_HISTORY: '/store/payment-history',
  STORE_EXCHANGE_HISTORY: '/store/exchange-history',

  ADMIN_SETTLEMENTS: '/admin/settlements',
  ADMIN_DISTRIBUTION: '/admin/distribution',

  PENDING: '/pending',
  SETTINGS: '/settings',
} as const;