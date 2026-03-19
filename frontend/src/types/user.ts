export type UserRole = 'DONOR' | 'BENEFICIARY' | 'STORE' | 'ADMIN';

export interface User {
  id: number;
  name: string;
  email: string;
  role: UserRole;
}