import api from '@/api/axios';
import type { BaseResponse } from '@/types/api';
import type { LoginRequest, LoginResponse } from '@/types/auth';

export const signupDonor = async (payload: FormData | object) => {
  const response = await api.post('/api/auth/donor', payload);
  return response.data;
};

export const signupBeneficiary = async (payload: FormData | object) => {
  const response = await api.post('/api/auth/beneficiary', payload);
  return response.data;
};

export const signupStore = async (payload: FormData | object) => {
  const response = await api.post('/api/auth/store', payload);
  return response.data;
};

export const login = async (payload: LoginRequest) => {
  const response = await api.post<BaseResponse<LoginResponse>>('/api/auth/login', payload);
  return response.data;
};

export const logout = async () => {
  const response = await api.post('/api/auth/logout');
  return response.data;
};