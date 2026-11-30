// src/app/services/user.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { catchError, Observable, throwError } from 'rxjs';
import { API } from '../constants/api.endpoints';
import { RefResponse } from '../models/ref.model';
import { UserResponse, UserCreateRequest, UserUpdateRequest, ResetPasswordRequest } from '../models/users.model';

export type ApiError = {
  status: number;
  message: string;
  error?: string;
  path?: string;
  timestamp?: string;
  raw?: unknown;
};

@Injectable({ providedIn: 'root' })
export class UserService {
  constructor(private http: HttpClient) {}

  // ---------------- USERS ----------------

  list(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(API.users).pipe(catchError((e) => this.toApiError(e)));
  }

  me(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${API.users}/me`).pipe(catchError((e) => this.toApiError(e)));
  }

  get(id: number): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${API.users}/${id}`).pipe(catchError((e) => this.toApiError(e)));
  }

  create(payload: UserCreateRequest): Observable<UserResponse> {
    const body = this.normalizeCreate(payload);
    return this.http.post<UserResponse>(API.users, body).pipe(catchError((e) => this.toApiError(e)));
  }

  update(id: number, payload: UserUpdateRequest): Observable<UserResponse> {
    const body = this.normalizeUpdate(payload);
    return this.http.put<UserResponse>(`${API.users}/${id}`, body).pipe(catchError((e) => this.toApiError(e)));
  }

  setEnabled(id: number, value: boolean): Observable<UserResponse> {
    const params = new HttpParams().set('value', String(value));
    return this.http
      .put<UserResponse>(`${API.users}/${id}/enabled`, null, { params })
      .pipe(catchError((e) => this.toApiError(e)));
  }

  resetPassword(id: number, payload: ResetPasswordRequest): Observable<void> {
    const body: ResetPasswordRequest = { newPassword: (payload?.newPassword ?? '').trim() };
    return this.http
      .put<void>(`${API.users}/${id}/password`, body)
      .pipe(catchError((e) => this.toApiError(e)));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API.users}/${id}`).pipe(catchError((e) => this.toApiError(e)));
  }

  // ---------------- REF ----------------

  listMinisteres(): Observable<RefResponse[]> {
    return this.http.get<RefResponse[]>(`${API.ref}/ministeres`).pipe(catchError((e) => this.toApiError(e)));
  }

  // ---------------- Helpers ----------------

  private normalizeCreate(p: UserCreateRequest): UserCreateRequest {
    return {
      username: (p.username ?? '').trim(),
      password: (p.password ?? '').trim(),
      role: p.role,
      nomComplet: p.nomComplet?.trim() || null,
      email: p.email?.trim() || null,
      ministereId: p.ministereId ?? null,
      enabled: p.enabled ?? null,
    };
  }

  private normalizeUpdate(p: UserUpdateRequest): UserUpdateRequest {
    return {
      role: p.role,
      nomComplet: p.nomComplet?.trim() || null,
      email: p.email?.trim() || null,
      ministereId: p.ministereId ?? null,
      enabled: p.enabled ?? null,
    };
  }

  private toApiError(err: unknown): Observable<never> {
    if (!(err instanceof HttpErrorResponse)) {
      return throwError((): ApiError => ({
        status: 0,
        message: 'Erreur inconnue (client).',
        raw: err,
      }));
    }

    const body = err.error as any;
    const msg =
      (typeof body === 'object' && body && (body.message || body.error)) ||
      (typeof body === 'string' ? body : null) ||
      err.message ||
      'Erreur HTTP.';

    return throwError((): ApiError => ({
      status: err.status ?? 0,
      message: String(msg),
      error: body?.error,
      path: body?.path,
      timestamp: body?.timestamp,
      raw: body,
    }));
  }
}