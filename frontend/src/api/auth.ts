import api from '@/api/axios';
import type { AuthResponse, LoginRequest, LoginResponse, SignupDonorRequest, SignupResponse } from '@/types/auth';

export const signupDonor = async (payload: SignupDonorRequest) => {
  const response = await api.post<AuthResponse<SignupResponse>>('/auth/donor', payload);
  return response.data;
};

export const signupBeneficiary = async (payload: FormData | object) => {
  const response = await api.post('/auth/beneficiary', payload);
  return response.data;
};

export const signupStore = async (payload: FormData | object) => {
  const response = await api.post('/auth/store', payload);
  return response.data;
};

export const login = async (payload: LoginRequest) => {
  const response = await api.post<AuthResponse<LoginResponse>>('/auth/login', payload);
  return response.data;
};

export const logout = async () => {
  const response = await api.post('/auth/logout');
  return response.data;
};
