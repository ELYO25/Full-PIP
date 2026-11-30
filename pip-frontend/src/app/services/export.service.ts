import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';

@Injectable({ providedIn: 'root' })
export class ExportsService {
  constructor(private http: HttpClient) {}

  exportProjetsXlsx(): Observable<Blob> {
    return this.http.get(`${API.exports}/projets.xlsx`, {
      responseType: 'blob',
    });
  }

  exportProjetsCsv(): Observable<Blob> {
    return this.http.get(`${API.exports}/projets.csv`, {
      responseType: 'blob',
    });
  }

  download(blob: Blob, filename: string): void {
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    window.URL.revokeObjectURL(url);
  }
}