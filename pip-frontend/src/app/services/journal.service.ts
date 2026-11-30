import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';
import type { Page } from '../models/page.model';
import type { JournalMetier } from '../models/journal.model';

@Injectable({ providedIn: 'root' })
export class JournalService {
  constructor(private http: HttpClient) {}

  page(opts?: { page?: number; size?: number; actor?: string | null }): Observable<Page<JournalMetier>> {
    let params = new HttpParams()
      .set('page', String(opts?.page ?? 0))
      .set('size', String(opts?.size ?? 20));

    const actor = (opts?.actor ?? '').trim();
    if (actor) params = params.set('actor', actor);

    return this.http.get<Page<JournalMetier>>(API.journal, { params });
  }

  pageByEntity(opts: {
    type: string; // required
    id: number;   // required
    page?: number;
    size?: number;
  }): Observable<Page<JournalMetier>> {
    let params = new HttpParams()
      .set('type', opts.type)
      .set('id', String(opts.id))
      .set('page', String(opts.page ?? 0))
      .set('size', String(opts.size ?? 20));

    return this.http.get<Page<JournalMetier>>(`${API.journal}/entity`, { params });
  }
}