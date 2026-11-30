import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, shareReplay } from 'rxjs';

export type GeoJson = any;

@Injectable({ providedIn: 'root' })
export class GeojsonService {
  constructor(private http: HttpClient) {}

  // assets/geojson/admX.geojson
  load(name: 'adm0' | 'adm1' | 'adm2' | 'adm3' | 'adm4'): Observable<GeoJson> {
    return this.http
      .get<GeoJson>(`assets/geojson/${name}.geojson`)
      .pipe(shareReplay(1));
  }
}