// src/app/models/user.model.ts

export type RoleName = 'ADMIN' | 'MINISTERE' | 'AUDITEUR' | 'VISITEUR';

export interface UserResponse {
  id: number;
  username: string;
  role: RoleName;
  enabled: boolean;

  nomComplet?: string | null;
  email?: string | null;
  ministereId?: number | null;
}

export interface UserCreateRequest {
  username: string;     // required
  password: string;     // required
  role: RoleName;       // required
  nomComplet?: string | null;
  email?: string | null;
  ministereId?: number | null;
  enabled?: boolean | null;
}

export interface UserUpdateRequest {
  role: RoleName; // required
  nomComplet?: string | null;
  email?: string | null;
  ministereId?: number | null;
  enabled?: boolean | null;
}

export interface ResetPasswordRequest {
  newPassword: string; // required
}

// Pour le dropdown ministeres (GET /api/ref/ministeres)
export interface RefResponse {
  id: number;
  code?: string | null;
  nom?: string | null;
}