import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import type { ProjetRequest, ProjetResponse } from '../models/projet.model';
import { API } from '../constants/api.endpoints';

@Injectable({ providedIn: 'root' })
export class ProjetService {
  constructor(private http: HttpClient) {}

  // GET /api/projets?ministereId=&regionId=&districtId=&communeId=
  list(params?: {
    ministereId?: number | null;
    regionId?: number | null;
    districtId?: number | null;
    communeId?: number | null;
  }): Observable<ProjetResponse[]> {
    let httpParams = new HttpParams();

    if (params?.ministereId != null) {
      httpParams = httpParams.set('ministereId', String(params.ministereId));
    }
    if (params?.regionId != null) {
      httpParams = httpParams.set('regionId', String(params.regionId));
    }
    if (params?.districtId != null) {
      httpParams = httpParams.set('districtId', String(params.districtId));
    }
    if (params?.communeId != null) {
      httpParams = httpParams.set('communeId', String(params.communeId));
    }

    return this.http.get<ProjetResponse>(API.projets, { params: httpParams }) as any;
  }

  // GET /api/projets/{id}
  getById(id: number): Observable<ProjetResponse> {
    return this.http.get<ProjetResponse>(`${API.projets}/${id}`);
  }

  // POST /api/projets
  create(payload: ProjetRequest): Observable<ProjetResponse> {
    return this.http.post<ProjetResponse>(API.projets, payload);
  }

  // PUT /api/projets/{id}
  update(id: number, payload: ProjetRequest): Observable<ProjetResponse> {
    return this.http.put<ProjetResponse>(`${API.projets}/${id}`, payload);
  }

  // DELETE /api/projets/{id}
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API.projets}/${id}`);
  }
}