import type { UserRole } from './user';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse<T> {
  isSuccess: boolean;
  message: string;
  result: T;
}

export interface LoginResponse {
  accessToken: string;
  role?: UserRole;
}

export interface LoginErrorResponse {
  status: number;
  message: string;
  errorCode: string;
}

export interface DecodedTokenPayload {
  role?: UserRole;
  userRole?: UserRole;
  auth?: UserRole;
}
