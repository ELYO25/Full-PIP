import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import type {
  PhotoTerrainResponse,
  SuiviBudgetaireRequest,
  SuiviBudgetaireResponse,
  SuiviTrimestrielRequest,
  SuiviTrimestrielResponse,
  ValidationRequest,
} from '../models/suivi.model';
import { API } from '../constants/api.endpoints';

@Injectable({ providedIn: 'root' })
export class SuiviService {
  constructor(private http: HttpClient) {}

  // ---------------- BUDGET ----------------
  getBudget(projetId: number): Observable<SuiviBudgetaireResponse> {
    return this.http.get<SuiviBudgetaireResponse>(`${API.budgets}/projets/${projetId}`);
  }

  upsertBudget(projetId: number, payload: SuiviBudgetaireRequest): Observable<SuiviBudgetaireResponse> {
    return this.http.put<SuiviBudgetaireResponse>(`${API.budgets}/projets/${projetId}`, payload);
  }

  deleteBudget(projetId: number): Observable<void> {
    return this.http.delete<void>(`${API.budgets}/projets/${projetId}`);
  }

  // --------------- TRIMESTRES ---------------
  listTrimestres(projetId: number): Observable<SuiviTrimestrielResponse[]> {
    return this.http.get<SuiviTrimestrielResponse[]>(`${API.trimestres}/projets/${projetId}`);
  }

  getTrimestre(suiviId: number): Observable<SuiviTrimestrielResponse> {
    return this.http.get<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}`);
  }

  createTrimestre(projetId: number, payload: SuiviTrimestrielRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.post<SuiviTrimestrielResponse>(`${API.trimestres}/projets/${projetId}`, payload);
  }

  updateTrimestre(suiviId: number, payload: SuiviTrimestrielRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.put<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}`, payload);
  }

  deleteTrimestre(suiviId: number): Observable<void> {
    return this.http.delete<void>(`${API.trimestres}/${suiviId}`);
  }

  validateTrimestre(suiviId: number, payload: ValidationRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.put<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}/validation`, payload);
  }

  // ---------------- PHOTOS ----------------
  listPhotos(suiviId: number): Observable<PhotoTerrainResponse[]> {
    return this.http.get<PhotoTerrainResponse[]>(`${API.trimestres}/${suiviId}/photos`);
  }

  uploadPhoto(suiviId: number, file: File, commentaire?: string): Observable<PhotoTerrainResponse> {
    const fd = new FormData();
    fd.append('file', file, file.name);
    if (commentaire != null && commentaire.trim() !== '') fd.append('commentaire', commentaire.trim());
    return this.http.post<PhotoTerrainResponse>(`${API.trimestres}/${suiviId}/photos`, fd);
  }

  deletePhoto(photoId: number): Observable<void> {
    return this.http.delete<void>(`${API.trimestres}/photos/${photoId}`);
  }

  downloadUrl(photoId: number): string {
    return `${API.trimestres}/photos/${photoId}/download`;
  }
}