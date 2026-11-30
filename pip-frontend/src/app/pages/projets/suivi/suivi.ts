import { CommonModule } from '@angular/common';
import { Component, computed, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, finalize, forkJoin, of, switchMap, tap } from 'rxjs';

import { SuiviService } from '../../../services/suivi.service';
import type {
  PhotoTerrainResponse,
  SuiviBudgetaireResponse,
  SuiviTrimestrielResponse,
  Trimestre,
} from '../../../models/suivi.model';

@Component({
  selector: 'app-projet-suivi',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './suivi.html',
  styleUrl: './suivi.scss',
})
export class Suivi {
  loading = false;
  error: string | null = null;

  readonly projetIdSig = signal<number | null>(null);

  // UI
  tab: 'BUDGET' | 'TRIMESTRES' = 'BUDGET';

  // Data
  budget: SuiviBudgetaireResponse | null = null;
  trimestres: SuiviTrimestrielResponse[] = [];

  selectedSuiviId: number | null = null;
  selectedSuivi = computed(() => this.trimestres.find((s) => s.id === this.selectedSuiviId) ?? null);

  photos: PhotoTerrainResponse[] = [];
  uploading = false;

  readonly trimestreOptions: { value: Trimestre; label: string }[] = [
    { value: 'T1', label: 'T1' },
    { value: 'T2', label: 'T2' },
    { value: 'T3', label: 'T3' },
    { value: 'T4', label: 'T4' },
  ];

    budgetForm!: FormGroup;
  suiviForm!: FormGroup;
  validationForm!: FormGroup;

  // ---- actions flags
  savingBudget = false;
  savingSuivi = false;
  validating = false;
  deletingSuivi = false;

  constructor(
    private route: ActivatedRoute,
    private suiviApi: SuiviService,
    private fb: FormBuilder
  ) {

     this.budgetForm = this.fb.group({
      budgetInitial: [0, [Validators.required, Validators.min(0)]],
      budgetEngage: [0, [Validators.required, Validators.min(0)]],
      budgetPaye: [0, [Validators.required, Validators.min(0)]],
      commentaire: [''],
    });

    this.suiviForm = this.fb.group({
      id: [null as number | null],
      annee: [new Date().getFullYear(), [Validators.required, Validators.min(2000), Validators.max(2100)]],
      trimestre: ['T1' as Trimestre, [Validators.required]],
      tauxAvancement: [0, [Validators.required, Validators.min(0), Validators.max(100)]],
      commentaire: [''],
    });

    this.validationForm = this.fb.group({
      valide: [true, [Validators.required]],
      commentaireValidation: [''],
    });

    this.boot();
  }

  private boot(): void {
    this.loading = true;
    this.error = null;

    this.route.paramMap
      .pipe(
        switchMap((pm) => {
          const idStr = pm.get('id');
          const id = idStr ? Number(idStr) : null;
          const safeId = idStr && Number.isFinite(id) ? (id as number) : null;
          this.projetIdSig.set(safeId);

          if (!safeId) return of(null);

          // Charger budget + trimestres en parallèle.
          return forkJoin({
            budget: this.suiviApi.getBudget(safeId).pipe(catchError(() => of(null))),
            trimestres: this.suiviApi.listTrimestres(safeId).pipe(catchError(() => of([]))),
          }).pipe(
            tap(({ budget, trimestres }) => {
              this.budget = budget;
              this.trimestres = (trimestres ?? []).slice().sort((a, b) => (b.annee - a.annee) || (b.trimestre.localeCompare(a.trimestre)));

              // patch budgetForm si existant
              if (budget) {
                this.budgetForm.patchValue({
                  budgetInitial: budget.budgetInitial ?? 0,
                  budgetEngage: budget.budgetEngage ?? 0,
                  budgetPaye: budget.budgetPaye ?? 0,
                  commentaire: budget.commentaire ?? '',
                });
              }

              // auto-select dernier suivi si présent
              if (this.trimestres.length && this.selectedSuiviId == null) {
                this.selectSuivi(this.trimestres[0].id);
              }
            })
          );
        }),
        finalize(() => (this.loading = false))
      )
      .subscribe({
        error: (e) => {
          console.error(e);
          this.error = this.extractError(e, 'Chargement impossible.');
        },
      });
  }

  setTab(t: 'BUDGET' | 'TRIMESTRES'): void {
    this.tab = t;
  }

  // -------------------- Budget --------------------
  saveBudget(): void {
    this.error = null;
    const projetId = this.projetIdSig();
    if (!projetId) return;

    if (this.budgetForm.invalid) {
      this.budgetForm.markAllAsTouched();
      return;
    }

    const v: any = this.budgetForm.getRawValue();
    const payload = {
      budgetInitial: Number(v.budgetInitial ?? 0),
      budgetEngage: Number(v.budgetEngage ?? 0),
      budgetPaye: Number(v.budgetPaye ?? 0),
      commentaire: String(v.commentaire ?? '').trim() || null,
    };

    this.savingBudget = true;
    this.suiviApi
      .upsertBudget(projetId, payload)
      .pipe(finalize(() => (this.savingBudget = false)))
      .subscribe({
        next: (saved) => (this.budget = saved),
        error: (e) => (this.error = this.extractError(e, 'Sauvegarde budget impossible.')),
      });
  }

  removeBudget(): void {
    this.error = null;
    const projetId = this.projetIdSig();
    if (!projetId) return;

    this.savingBudget = true;
    this.suiviApi
      .deleteBudget(projetId)
      .pipe(finalize(() => (this.savingBudget = false)))
      .subscribe({
        next: () => {
          this.budget = null;
          this.budgetForm.patchValue({ budgetInitial: 0, budgetEngage: 0, budgetPaye: 0, commentaire: '' });
        },
        error: (e) => (this.error = this.extractError(e, 'Suppression budget impossible.')),
      });
  }

  // -------------------- Trimestres --------------------
  newSuivi(): void {
    this.suiviForm.reset({
      id: null,
      annee: new Date().getFullYear(),
      trimestre: 'T1',
      tauxAvancement: 0,
      commentaire: '',
    });
    this.validationForm.reset({ valide: true, commentaireValidation: '' });
    this.selectedSuiviId = null;
    this.photos = [];
  }

  editSuivi(s: SuiviTrimestrielResponse): void {
    this.suiviForm.patchValue({
      id: s.id,
      annee: s.annee,
      trimestre: s.trimestre,
      tauxAvancement: s.tauxAvancement,
      commentaire: s.commentaire ?? '',
    });
    this.validationForm.patchValue({
      valide: !!s.valide,
      commentaireValidation: s.commentaireValidation ?? '',
    });
    this.selectSuivi(s.id);
  }

  saveSuivi(): void {
    this.error = null;
    const projetId = this.projetIdSig();
    if (!projetId) return;

    if (this.suiviForm.invalid) {
      this.suiviForm.markAllAsTouched();
      return;
    }

    const v: any = this.suiviForm.getRawValue();
    const payload = {
      annee: Number(v.annee),
      trimestre: v.trimestre,
      tauxAvancement: Number(v.tauxAvancement),
      commentaire: String(v.commentaire ?? '').trim() || null,
    };

    this.savingSuivi = true;

    const id = v.id as number | null;
    const req$ = id ? this.suiviApi.updateTrimestre(id, payload) : this.suiviApi.createTrimestre(projetId, payload);

    req$
      .pipe(
        switchMap(() => this.suiviApi.listTrimestres(projetId)),
        finalize(() => (this.savingSuivi = false))
      )
      .subscribe({
        next: (list) => {
          this.trimestres = (list ?? []).slice().sort((a, b) => (b.annee - a.annee) || (b.trimestre.localeCompare(a.trimestre)));
          // reselect
          const newId = id ?? (this.trimestres[0]?.id ?? null);
          if (newId) this.selectSuivi(newId);
        },
        error: (e) => (this.error = this.extractError(e, 'Sauvegarde suivi impossible.')),
      });
  }

  deleteSelectedSuivi(): void {
    this.error = null;
    const projetId = this.projetIdSig();
    const suiviId = this.selectedSuiviId;
    if (!projetId || !suiviId) return;

    this.deletingSuivi = true;
    this.suiviApi
      .deleteTrimestre(suiviId)
      .pipe(
        switchMap(() => this.suiviApi.listTrimestres(projetId)),
        finalize(() => (this.deletingSuivi = false))
      )
      .subscribe({
        next: (list) => {
          this.trimestres = (list ?? []).slice().sort((a, b) => (b.annee - a.annee) || (b.trimestre.localeCompare(a.trimestre)));
          this.newSuivi();
          if (this.trimestres.length) this.selectSuivi(this.trimestres[0].id);
        },
        error: (e) => (this.error = this.extractError(e, 'Suppression suivi impossible.')),
      });
  }

  validateSelected(): void {
    this.error = null;
    const projetId = this.projetIdSig();
    const suiviId = this.selectedSuiviId;
    if (!projetId || !suiviId) return;

    if (this.validationForm.invalid) {
      this.validationForm.markAllAsTouched();
      return;
    }

    const v: any = this.validationForm.getRawValue();
    const payload = {
      valide: !!v.valide,
      commentaireValidation: String(v.commentaireValidation ?? '').trim() || null,
    };

    this.validating = true;
    this.suiviApi
      .validateTrimestre(suiviId, payload)
      .pipe(
        switchMap(() => this.suiviApi.listTrimestres(projetId)),
        finalize(() => (this.validating = false))
      )
      .subscribe({
        next: (list) => {
          this.trimestres = (list ?? []).slice().sort((a, b) => (b.annee - a.annee) || (b.trimestre.localeCompare(a.trimestre)));
          this.selectSuivi(suiviId);
        },
        error: (e) => (this.error = this.extractError(e, 'Validation impossible.')),
      });
  }

  selectSuivi(id: number): void {
    this.selectedSuiviId = id;
    this.loadPhotos(id);
  }

  private loadPhotos(suiviId: number): void {
    this.photos = [];
    this.suiviApi.listPhotos(suiviId).subscribe({
      next: (list) => (this.photos = list ?? []),
      error: () => (this.photos = []),
    });
  }

  uploadPhoto(ev: Event): void {
    const suiviId = this.selectedSuiviId;
    if (!suiviId) return;

    const input = ev.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    const commentaire = prompt('Commentaire (optionnel) :') ?? '';

    this.uploading = true;
    this.suiviApi
      .uploadPhoto(suiviId, file, commentaire)
      .pipe(finalize(() => (this.uploading = false)))
      .subscribe({
        next: () => {
          this.loadPhotos(suiviId);
          input.value = '';
        },
        error: (e) => {
          input.value = '';
          this.error = this.extractError(e, "Upload photo impossible.");
        },
      });
  }

  deletePhoto(photoId: number): void {
    const suiviId = this.selectedSuiviId;
    if (!suiviId) return;

    this.suiviApi.deletePhoto(photoId).subscribe({
      next: () => this.loadPhotos(suiviId),
      error: (e) => (this.error = this.extractError(e, 'Suppression photo impossible.')),
    });
  }

  photoDownload(photoId: number): string {
    return this.suiviApi.downloadUrl(photoId);
  }

  // -------------------- Helpers --------------------
  money(n: number | null | undefined): string {
    if (n == null) return '—';
    try {
      return new Intl.NumberFormat('fr-MG', { maximumFractionDigits: 0 }).format(n) + ' Ar';
    } catch {
      return String(n) + ' Ar';
    }
  }

  private extractError(e: any, fallback: string): string {
    return String(e?.error?.message || e?.error?.error || e?.message || fallback);
  }
}