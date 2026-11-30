// src/app/services/map.service.ts
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, Observable, throwError } from 'rxjs';
import { API } from '../constants/api.endpoints';
import type { AdmLevel, GeoJsonFeatureCollection } from '../models/map.model';

@Injectable({ providedIn: 'root' })
export class MapService {
  constructor(private http: HttpClient) {}

  /**
   * Admin boundaries (GeoJSON).
   * 1) Try backend: GET {API.map}/admin/{ADMx}
   * 2) Fallback assets: assets/geojson/adm{n}.geojson
   */
  getAdminGeo(level: AdmLevel): Observable<GeoJsonFeatureCollection> {
    const apiUrl = `${API.map}/admin/${level}`;

    return this.http.get<GeoJsonFeatureCollection>(apiUrl).pipe(
      catchError((_apiErr) => {
        // fallback assets (ton arborescence contient assets/geojson/adm0..adm5.geojson)
        const assetUrl = this.assetForLevel(level);
        if (!assetUrl) return throwError(() => _apiErr);
        return this.http.get<GeoJsonFeatureCollection>(assetUrl);
      })
    );
  }

  private assetForLevel(level: AdmLevel): string | null {
    const map: Record<AdmLevel, string> = {
      ADM0: 'assets/geojson/adm0.geojson',
      ADM1: 'assets/geojson/adm1.geojson',
      ADM2: 'assets/geojson/adm2.geojson',
      ADM3: 'assets/geojson/adm3.geojson',
      ADM4: 'assets/geojson/adm4.geojson',
    };
    return map[level] ?? null;
  }
}