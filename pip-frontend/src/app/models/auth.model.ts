import type { RoleName } from '../constants/roles';

export type LoginRequest = {
  username: string;
  password: string;
};

export type LoginResponse = {
  accessToken: string;
  refreshToken: string;
  role: RoleName;
  ministereId: number | null;
};

export type MeResponse = {
  username: string;
  role: RoleName;
  ministereId: number | null;
};

export type AuthState = {
  accessToken: string | null;
  refreshToken: string | null;
  role: RoleName | null;
  ministereId: number | null;
  username: string | null;
};

export const EMPTY_AUTH_STATE: AuthState = {
  accessToken: null,
  refreshToken: null,
  role: null,
  ministereId: null,
  username: null,
};