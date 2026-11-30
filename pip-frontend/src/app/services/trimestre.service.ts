import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';

export type Trimestre = 'T1' | 'T2' | 'T3' | 'T4';

export type SuiviTrimestrielRequest = {
  annee?: number;
  trimestre: Trimestre;
  tauxAvancement?: number | null; // 0..100
  commentaire?: string | null;

  // compat éventuelle (tu les envoies aussi)
  avancement?: number | null;
  observation?: string | null;
};

export type ValidationRequest = {
  valide: boolean;
  commentaireValidation?: string | null;
};

export type SuiviTrimestrielResponse = {
  id: number;
  projetId: number;
  trimestre: Trimestre;
  tauxAvancement: number | null;
  commentaire: string | null;

  valide: boolean | null;
  commentaireValidation: string | null;

  createdAt?: string | null;
  updatedAt?: string | null;
};

export type PhotoTerrainResponse = {
  id: number;
  originalName: string;
  contentType?: string | null;
  commentaire?: string | null;
  createdAt?: string | null;
};

@Injectable({ providedIn: 'root' })
export class TrimestreService {
  constructor(private http: HttpClient) {}

  listByProjet(projetId: number): Observable<SuiviTrimestrielResponse[]> {
    return this.http.get<SuiviTrimestrielResponse[]>(`${API.trimestres}/projets/${projetId}`);
  }

  get(suiviId: number): Observable<SuiviTrimestrielResponse> {
    return this.http.get<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}`);
  }

  create(projetId: number, payload: SuiviTrimestrielRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.post<SuiviTrimestrielResponse>(`${API.trimestres}/projets/${projetId}`, payload);
  }

  update(suiviId: number, payload: SuiviTrimestrielRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.put<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}`, payload);
  }

  delete(suiviId: number): Observable<void> {
    return this.http.delete<void>(`${API.trimestres}/${suiviId}`);
  }

  validate(suiviId: number, payload: ValidationRequest): Observable<SuiviTrimestrielResponse> {
    return this.http.put<SuiviTrimestrielResponse>(`${API.trimestres}/${suiviId}/validation`, payload);
  }

  // --- PHOTOS (routes exactes) ---
  listPhotos(suiviId: number): Observable<PhotoTerrainResponse[]> {
    return this.http.get<PhotoTerrainResponse[]>(`${API.trimestres}/${suiviId}/photos`);
  }

  photoDownloadUrl(photoId: number): string {
    return `${API.trimestres}/photos/${photoId}/download`;
  }

  uploadPhoto(suiviId: number, file: File, commentaire?: string | null): Observable<PhotoTerrainResponse> {
    const fd = new FormData();
    fd.append('file', file); // DOIT être "file"
    let params = new HttpParams();
    const c = (commentaire ?? '').trim();
    if (c) params = params.set('commentaire', c);
    // ✅ typage strict: renvoie PhotoTerrainResponse (le back renvoie l’objet photo créé)
    return this.http.post<PhotoTerrainResponse>(`${API.trimestres}/${suiviId}/photos`, fd, { params });
  }

  // ✅ blob pour affichage inline (JWT via interceptor)
  downloadPhotoBlob(photoId: number): Observable<Blob> {
    return this.http.get(this.photoDownloadUrl(photoId), { responseType: 'blob' });
  }

  deletePhoto(photoId: number): Observable<void> {
    return this.http.delete<void>(`${API.trimestres}/photos/${photoId}`);
  }
}