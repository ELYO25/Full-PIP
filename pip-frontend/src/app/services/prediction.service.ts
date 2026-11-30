// src/app/services/prediction.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { catchError, Observable, throwError } from 'rxjs';
import { API } from '../constants/api.endpoints';
import type { PredictionResponse } from '../models/prediction.model';

export type ApiError = {
  status: number;
  message: string;
  error?: string;
  path?: string;
  timestamp?: string;
  raw?: unknown;
};

@Injectable({ providedIn: 'root' })
export class PredictionService {
  constructor(private http: HttpClient) {}

  /** GET /api/predictions */
  listVisible(): Observable<PredictionResponse[]> {
    return this.http
      .get<PredictionResponse[]>(API.predictions)
      .pipe(catchError((e) => this.toApiError(e)));
  }

  /** GET /api/predictions/projet/{projetId} */
  predictOne(projetId: number): Observable<PredictionResponse> {
    return this.http
      .get<PredictionResponse>(`${API.predictions}/projet/${projetId}`)
      .pipe(catchError((e) => this.toApiError(e)));
  }

  private toApiError(err: unknown): Observable<never> {
    if (!(err instanceof HttpErrorResponse)) {
      return throwError((): ApiError => ({
        status: 0,
        message: 'Erreur inconnue (client).',
        raw: err,
      }));
    }

    const body = err.error as any;
    const msg =
      (typeof body === 'object' && body && (body.message || body.error)) ||
      (typeof body === 'string' ? body : null) ||
      err.message ||
      'Erreur HTTP.';

    return throwError((): ApiError => ({
      status: err.status ?? 0,
      message: String(msg),
      error: body?.error,
      path: body?.path,
      timestamp: body?.timestamp,
      raw: body,
    }));
  }
}