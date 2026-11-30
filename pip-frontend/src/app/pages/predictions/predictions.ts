// src/app/pages/predictions/predictions.ts
import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { PredictionService, type ApiError } from '../../services/prediction.service';
import type { PredictionResponse } from '../../models/prediction.model';

@Component({
  selector: 'app-predictions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './predictions.html',
  styleUrls: ['./predictions.scss'],
})
export class Predictions {
  private readonly service = inject(PredictionService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly infoMsg = signal<string | null>(null);

  readonly list = signal<PredictionResponse[]>([]);
  readonly selected = signal<PredictionResponse | null>(null);

  readonly form = this.fb.nonNullable.group({
    projetId: [null as number | null, [Validators.required, Validators.min(1)]],
  });

  readonly topRisk = computed(() =>
    [...this.list()]
      .map((p) => ({
        ...p,
        score: Math.max(p.risqueRetard ?? 0, p.risqueDepassementBudget ?? 0),
      }))
      .sort((a, b) => b.score - a.score)
      .slice(0, 10)
  );

  constructor() {
    this.refresh();
  }

  refresh(): void {
    this.clearMessages();
    this.loading.set(true);
    this.service.listVisible().subscribe({
      next: (data) => this.list.set(data ?? []),
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  loadOne(): void {
    this.clearMessages();
    if (this.form.invalid) {
      this.errorMsg.set('projetId requis.');
      this.form.markAllAsTouched();
      return;
    }

    const id = Number(this.form.controls.projetId.value);
    this.loading.set(true);
    this.service.predictOne(id).subscribe({
      next: (p) => {
        this.selected.set(p);
        this.infoMsg.set('Prédiction chargée.');
      },
      error: (e) => this.setError(e),
      complete: () => this.loading.set(false),
    });
  }

  openFromList(p: PredictionResponse): void {
    this.selected.set(p);
  }

  closeSelected(): void {
    this.selected.set(null);
  }

  score(p: PredictionResponse): number {
    return Math.max(p.risqueRetard ?? 0, p.risqueDepassementBudget ?? 0);
  }

  severityClass(p: PredictionResponse): 'low' | 'mid' | 'high' {
    const s = this.score(p);
    if (s >= 75) return 'high';
    if (s >= 50) return 'mid';
    return 'low';
  }

  private clearMessages(): void {
    this.errorMsg.set(null);
    this.infoMsg.set(null);
  }

  private setError(e: unknown): void {
    const err = e as ApiError;
    this.errorMsg.set(err?.message || 'Erreur.');
    console.error('API error', e);
  }
}