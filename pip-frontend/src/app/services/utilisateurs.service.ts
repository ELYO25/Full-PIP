import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';
import { UserResponse, UserCreateRequest, UserUpdateRequest, ResetPasswordRequest } from '../models/users.model';

@Injectable({ providedIn: 'root' })
export class UtilisateursService {
  constructor(private http: HttpClient) {}

  list(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(API.users);
  }

  me(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${API.users}/me`);
  }

  get(id: number): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${API.users}/${id}`);
  }

  create(payload: UserCreateRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(API.users, payload);
  }

  update(id: number, payload: UserUpdateRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${API.users}/${id}`, payload);
  }

  setEnabled(id: number, value: boolean): Observable<UserResponse> {
    const params = new HttpParams().set('value', String(value));
    return this.http.put<UserResponse>(`${API.users}/${id}/enabled`, null, { params });
  }

  resetPassword(id: number, payload: ResetPasswordRequest): Observable<void> {
    return this.http.put<void>(`${API.users}/${id}/password`, payload);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API.users}/${id}`);
  }
}