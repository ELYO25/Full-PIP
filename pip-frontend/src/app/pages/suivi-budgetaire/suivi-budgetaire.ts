import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators, type FormGroup } from '@angular/forms';
import { finalize } from 'rxjs';

import { BudgetService, type SuiviBudgetaireResponse, type SuiviBudgetaireRequest } from '../../services/budget.service';

@Component({
  selector: 'app-suivi-budgetaire',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './suivi-budgetaire.html',
  styleUrl: './suivi-budgetaire.scss',
})
export class SuiviBudgetaire {
  loading = false;
  saving = false;
  deleting = false;
  error: string | null = null;

  projetId!: number;
  data: SuiviBudgetaireResponse | null = null;

  form!: FormGroup;

  constructor(
    private route: ActivatedRoute,
    private fb: FormBuilder,
    private budgets: BudgetService
  ) {
    this.form = this.fb.group({
      budgetInitial: [null as number | null, [Validators.min(0)]],
      budgetEngage: [null as number | null, [Validators.min(0)]],
      budgetPaye: [null as number | null, [Validators.min(0)]],
    });

    this.init();
  }

  private init(): void {
    const pidStr =
      this.route.snapshot.paramMap.get('projetId') ??
      this.route.snapshot.paramMap.get('id'); // fallback si route = /projets/:id/...

    const pid = pidStr ? Number(pidStr) : NaN;
    if (!Number.isFinite(pid)) {
      this.error = 'projetId manquant dans la route.';
      return;
    }
    this.projetId = pid;
    this.reload();
  }

reload(): void {
  this.loading = true;
  this.error = null;

  this.budgets
    .getByProjet(this.projetId)
    .pipe(finalize(() => (this.loading = false)))
    .subscribe({
      next: (res) => {
        this.data = res;
        this.form.patchValue({
          budgetInitial: res.budgetInitial ?? null,
          budgetEngage: res.budgetEngage ?? null,
          budgetPaye: res.budgetPaye ?? null,
        });
      },
      error: (e) => {
        if (e?.status === 404) {
          // Aucun suivi budgétaire créé encore → on affiche un formulaire vide
          this.data = null;
          this.form.reset({
            budgetInitial: null,
            budgetEngage: null,
            budgetPaye: null,
          });
          this.error = null; // pas une erreur bloquante
          return;
        }
        this.error = this.extractError(e, 'Chargement budget impossible.');
      },
    });
  }

  submit(): void {
    this.error = null;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.getRawValue() as any;

    const payload: SuiviBudgetaireRequest = {
      budgetInitial: v.budgetInitial ?? null,
      budgetEngage: v.budgetEngage ?? null,
      budgetPaye: v.budgetPaye ?? null,
    };

    this.saving = true;
    this.budgets
      .upsert(this.projetId, payload)
      .pipe(finalize(() => (this.saving = false)))
      .subscribe({
        next: (saved) => {
          this.data = saved;
          this.form.markAsPristine();
        },
        error: (e) => (this.error = this.extractError(e, 'Enregistrement impossible.')),
      });
  }

  remove(): void {
    if (!confirm('Supprimer le suivi budgétaire de ce projet ?')) return;

    this.deleting = true;
    this.error = null;

    this.budgets
      .deleteByProjet(this.projetId)
      .pipe(finalize(() => (this.deleting = false)))
      .subscribe({
        next: () => {
          this.data = null;
          this.form.reset({
            budgetInitial: null,
            budgetEngage: null,
            budgetPaye: null,
          });
        },
        error: (e) => (this.error = this.extractError(e, 'Suppression impossible.')),
      });
  }

  restantUi(): string {
    const bi = Number(this.form.get('budgetInitial')?.value ?? 0);
    const be = Number(this.form.get('budgetEngage')?.value ?? 0);
    const bp = Number(this.form.get('budgetPaye')?.value ?? 0);
    const restant = (Number.isFinite(bi) ? bi : 0) - (Number.isFinite(bp) ? bp : 0);
    const engaged = (Number.isFinite(be) ? be : 0);
    // restant “pro” simple : initial - payé ; (engagé affiché séparément)
    return this.moneyAr(restant);
  }

  moneyAr(v: number | null | undefined): string {
    const n = typeof v === 'number' ? v : v == null ? null : Number(v);
    if (n == null || !Number.isFinite(n)) return '—';

    const abs = Math.abs(n);
    if (abs >= 1_000_000_000) return `${(n / 1_000_000_000).toFixed(2)} Md Ar`;
    if (abs >= 1_000_000) return `${(n / 1_000_000).toFixed(2)} M Ar`;
    return `${Math.round(n).toLocaleString('fr-FR')} Ar`;
  }

  private extractError(e: any, fallback: string): string {
    return String(e?.error?.message || e?.error?.error || e?.message || fallback);
  }
}