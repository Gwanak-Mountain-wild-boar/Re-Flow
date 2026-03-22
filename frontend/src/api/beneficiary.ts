import api from '@/api/axios';

export const getBeneficiaryHistory = async () => {
  const response = await api.get('/api/beneficiary/history');
  return response.data;
};

export const pay = async (payload: {
  storeId: number;
  amount: number;
  pin: string;
}) => {
  const response = await api.post('/api/beneficiary/pay', payload);
  return response.data;
};