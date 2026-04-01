import type { UserRole } from './user';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse<T> {
  isSuccess: boolean;
  message: string;
  result: T;
  data?: T;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken?: string;
  role?: UserRole;
}

export interface SignupDonorRequest {
  email: string;
  password: string;
  name: string;
  account: string;
  pin: string;
}

export interface SignupResponse {
  accessToken: string;
}

export interface LoginErrorResponse {
  status: number;
  message: string;
  errorCode: string;
}

export interface DecodedTokenPayload {
  sub?: string;
  id?: number;
  userId?: number;
  role?: UserRole;
  userRole?: UserRole;
  auth?: UserRole;
}
