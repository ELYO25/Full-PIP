// src/app/core/utils/api.endpoints.ts
import { environment } from '../../environments/environment';

export const API = {
  baseUrl: environment.apiBaseUrl,
  auth: `${environment.apiBaseUrl}/api/auth`,
  users: `${environment.apiBaseUrl}/api/users`,
  projets: `${environment.apiBaseUrl}/api/projets`,
  ref: `${environment.apiBaseUrl}/api/ref`,
  dashboard: `${environment.apiBaseUrl}/api/dashboard`,
  map: `${environment.apiBaseUrl}/api/map`,
  budgets: `${environment.apiBaseUrl}/api/budgets`,
  trimestres: `${environment.apiBaseUrl}/api/trimestres`,
  logs: `${environment.apiBaseUrl}/api/logs`,
  journal: `${environment.apiBaseUrl}/api/journal`,
  exports: `${environment.apiBaseUrl}/api/exports`,
  predictions: `${environment.apiBaseUrl}/api/predictions`,
} as const;