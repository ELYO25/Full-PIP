import { BehaviorSubject } from 'rxjs';
import { EMPTY_AUTH_STATE, type AuthState } from '../models/auth.model';
import { STORAGE_KEYS } from '../constants/storage.keys';
import type { RoleName } from '../constants/roles';

export class AuthStateStore {
  private readonly subject = new BehaviorSubject<AuthState>(this.loadFromStorage());
  readonly state$ = this.subject.asObservable();

  get snapshot(): AuthState {
    return this.subject.value;
  }

  setState(next: Partial<AuthState>) {
    const merged: AuthState = { ...this.snapshot, ...next };
    this.subject.next(merged);
    this.persist(merged);
  }

  clear() {
    this.subject.next(EMPTY_AUTH_STATE);
    this.persist(EMPTY_AUTH_STATE);
  }

  private loadFromStorage(): AuthState {
    const accessToken = localStorage.getItem(STORAGE_KEYS.accessToken);
    const refreshToken = localStorage.getItem(STORAGE_KEYS.refreshToken);
    const role = (localStorage.getItem(STORAGE_KEYS.role) as RoleName | null) ?? null;

    const ministereIdRaw = localStorage.getItem(STORAGE_KEYS.ministereId);
    const ministereId = ministereIdRaw ? Number(ministereIdRaw) : null;

    const username = localStorage.getItem(STORAGE_KEYS.username);

    return {
      accessToken: accessToken || null,
      refreshToken: refreshToken || null,
      role,
      ministereId: Number.isFinite(ministereId as number) ? ministereId : null,
      username: username || null,
    };
  }

  private persist(s: AuthState) {
    if (s.accessToken) localStorage.setItem(STORAGE_KEYS.accessToken, s.accessToken);
    else localStorage.removeItem(STORAGE_KEYS.accessToken);

    if (s.refreshToken) localStorage.setItem(STORAGE_KEYS.refreshToken, s.refreshToken);
    else localStorage.removeItem(STORAGE_KEYS.refreshToken);

    if (s.role) localStorage.setItem(STORAGE_KEYS.role, s.role);
    else localStorage.removeItem(STORAGE_KEYS.role);

    if (s.ministereId !== null && s.ministereId !== undefined) {
      localStorage.setItem(STORAGE_KEYS.ministereId, String(s.ministereId));
    } else {
      localStorage.removeItem(STORAGE_KEYS.ministereId);
    }

    if (s.username) localStorage.setItem(STORAGE_KEYS.username, s.username);
    else localStorage.removeItem(STORAGE_KEYS.username);
  }
}