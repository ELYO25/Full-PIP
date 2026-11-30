import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, tap } from 'rxjs';
import { API } from '../constants/api.endpoints';
import { AuthStateStore } from '../security/auth.state';
import { EMPTY_AUTH_STATE, type AuthState, type LoginRequest, type LoginResponse, type MeResponse } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly store = new AuthStateStore();
  readonly state$ = this.store.state$;

  constructor(private http: HttpClient) {}

  get snapshot(): AuthState {
    return this.store.snapshot;
  }

  get isLoggedIn(): boolean {
    return !!this.snapshot.accessToken;
  }

  login(payload: LoginRequest): Observable<AuthState> {
    return this.http.post<LoginResponse>(`${API.auth}/login`, payload).pipe(
      map((res) => ({
        accessToken: res.accessToken,
        refreshToken: res.refreshToken,
        role: res.role,
        ministereId: res.ministereId,
        username: payload.username,
      })),
      tap((state) => this.store.setState(state))
    );
  }

  refresh(refreshToken: string): Observable<AuthState> {
    return this.http
      .post<LoginResponse>(`${API.auth}/refresh`, { refreshToken })
      .pipe(
        map((res) => ({
          accessToken: res.accessToken,
          refreshToken: res.refreshToken,
          role: res.role,
          ministereId: res.ministereId,
          username: this.snapshot.username,
        })),
        tap((state) => this.store.setState(state))
      );
  }

  me(): Observable<MeResponse> {
    return this.http.get<MeResponse>(`${API.auth}/me`).pipe(
      tap((me) => this.store.setState({ username: me.username, role: me.role, ministereId: me.ministereId }))
    );
  }

  logout(): void {
    this.store.clear();
  }

  setAccessToken(token: string | null) {
    this.store.setState({ accessToken: token });
  }

  clearAll() {
    this.store.clear();
  }
}