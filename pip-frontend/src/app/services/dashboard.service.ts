import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import type {
  DashboardKpiResponse,
  DashboardMinistereKpiResponse,
  DashboardRegionKpiResponse,
  DashboardStatutCountResponse,
} from '../models/dashboard.model';

import { API } from '../constants/api.endpoints';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  constructor(private http: HttpClient) {}

  kpis(): Observable<DashboardKpiResponse> {
    return this.http.get<DashboardKpiResponse>(`${API.dashboard}/kpis`);
  }

  byStatut(): Observable<DashboardStatutCountResponse[]> {
    return this.http.get<DashboardStatutCountResponse[]>(`${API.dashboard}/by-statut`);
  }

  byRegionTop(limit = 10): Observable<DashboardRegionKpiResponse[]> {
    return this.http.get<DashboardRegionKpiResponse[]>(`${API.dashboard}/by-region`, { params: { limit } });
  }

  byMinistereTop(limit = 10): Observable<DashboardMinistereKpiResponse[]> {
    return this.http.get<DashboardMinistereKpiResponse[]>(`${API.dashboard}/by-ministere`, { params: { limit } });
  }
}