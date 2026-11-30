import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import type { RefCreateRequest, RefItem, RefResponse } from '../models/ref.model';
import { API } from '../constants/api.endpoints';

@Injectable({ providedIn: 'root' })
export class RefService {
  constructor(private http: HttpClient) {}

  ministeres(): Observable<RefResponse[]> {
    return this.http.get<RefResponse[]>(`${API.ref}/ministeres`);
  }

  regions(): Observable<RefResponse[]> {
    return this.http.get<RefResponse[]>(`${API.ref}/regions`);
  }

  districts(regionId?: number | null): Observable<RefResponse[]> {
    let params = new HttpParams();
    if (regionId) params = params.set('regionId', String(regionId));
    return this.http.get<RefResponse[]>(`${API.ref}/districts`, { params });
  }

  communes(districtId?: number | null): Observable<RefResponse[]> {
    let params = new HttpParams();
    if (districtId) params = params.set('districtId', String(districtId));
    return this.http.get<RefResponse[]>(`${API.ref}/communes`, { params });
  }

    // -------- MINISTERES --------
  listMinisteres(): Observable<RefItem[]> {
    return this.http.get<RefItem[]>(`${API.ref}/ministeres`);
  }

  createMinistere(payload: RefCreateRequest): Observable<RefItem> {
    return this.http.post<RefItem>(`${API.ref}/ministeres`, payload);
  }

  updateMinistere(id: number, payload: RefCreateRequest): Observable<RefItem> {
    return this.http.put<RefItem>(`${API.ref}/ministeres/${id}`, payload);
  }

  deleteMinistere(id: number): Observable<void> {
    return this.http.delete<void>(`${API.ref}/ministeres/${id}`);
  }

  // -------- REGIONS --------
  listRegions(): Observable<RefItem[]> {
    return this.http.get<RefItem[]>(`${API.ref}/regions`);
  }

  createRegion(payload: RefCreateRequest): Observable<RefItem> {
    return this.http.post<RefItem>(`${API.ref}/regions`, payload);
  }

  updateRegion(id: number, payload: RefCreateRequest): Observable<RefItem> {
    return this.http.put<RefItem>(`${API.ref}/regions/${id}`, payload);
  }

  deleteRegion(id: number): Observable<void> {
    return this.http.delete<void>(`${API.ref}/regions/${id}`);
  }

  // -------- DISTRICTS --------
  listDistricts(regionId?: number | null): Observable<RefItem[]> {
    let params = new HttpParams();
    if (regionId != null) params = params.set('regionId', String(regionId));
    return this.http.get<RefItem[]>(`${API.ref}/districts`, { params });
  }

  createDistrict(payload: RefCreateRequest): Observable<RefItem> {
    return this.http.post<RefItem>(`${API.ref}/districts`, payload);
  }

  updateDistrict(id: number, payload: RefCreateRequest): Observable<RefItem> {
    return this.http.put<RefItem>(`${API.ref}/districts/${id}`, payload);
  }

  deleteDistrict(id: number): Observable<void> {
    return this.http.delete<void>(`${API.ref}/districts/${id}`);
  }

  // -------- COMMUNES --------
  listCommunes(districtId?: number | null): Observable<RefItem[]> {
    let params = new HttpParams();
    if (districtId != null) params = params.set('districtId', String(districtId));
    return this.http.get<RefItem[]>(`${API.ref}/communes`, { params });
  }

  createCommune(payload: RefCreateRequest): Observable<RefItem> {
    return this.http.post<RefItem>(`${API.ref}/communes`, payload);
  }

  updateCommune(id: number, payload: RefCreateRequest): Observable<RefItem> {
    return this.http.put<RefItem>(`${API.ref}/communes/${id}`, payload);
  }

  deleteCommune(id: number): Observable<void> {
    return this.http.delete<void>(`${API.ref}/communes/${id}`);
  }

}