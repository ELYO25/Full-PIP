import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';
import type { Page } from '../models/page.model';
import type { AuditLog } from '../models/audit-log.model';

@Injectable({ providedIn: 'root' })
export class LogsService {
  constructor(private http: HttpClient) {}

  page(opts?: { page?: number; size?: number; username?: string | null }): Observable<Page<AuditLog>> {
    let params = new HttpParams()
      .set('page', String(opts?.page ?? 0))
      .set('size', String(opts?.size ?? 20));

    const username = (opts?.username ?? '').trim();
    if (username) params = params.set('username', username);

    return this.http.get<Page<AuditLog>>(API.logs, { params });
  }
}