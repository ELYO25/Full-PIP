import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { API } from '../constants/api.endpoints';

export type SuiviBudgetaireRequest = {
  budgetInitial?: number | null;
  budgetEngage?: number | null;
  budgetPaye?: number | null;
};

export type SuiviBudgetaireResponse = {
  projetId: number;
  budgetInitial: number | null;
  budgetEngage: number | null;
  budgetPaye: number | null;
  restant: number | null;
  updatedAt?: string | null;
};

@Injectable({ providedIn: 'root' })
export class BudgetService {
  constructor(private http: HttpClient) {}

  getByProjet(projetId: number): Observable<SuiviBudgetaireResponse> {
    return this.http.get<SuiviBudgetaireResponse>(`${API.budgets}/projets/${projetId}`);
  }

  upsert(projetId: number, payload: SuiviBudgetaireRequest): Observable<SuiviBudgetaireResponse> {
    return this.http.put<SuiviBudgetaireResponse>(`${API.budgets}/projets/${projetId}`, payload);
  }

  deleteByProjet(projetId: number): Observable<void> {
    return this.http.delete<void>(`${API.budgets}/projets/${projetId}`);
  }
}