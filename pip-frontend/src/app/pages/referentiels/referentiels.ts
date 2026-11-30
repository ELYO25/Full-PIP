import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { RefService } from '../../services/ref.service';
import { RefKind, RefItem, RefCreateRequest } from '../../models/ref.model';

type UiState = {
  tab: RefKind;
  loading: boolean;
  error: string | null;

  ministeres: RefItem[];
  regions: RefItem[];
  districts: RefItem[];
  communes: RefItem[];

  regionFilterId: number | null;
  districtFilterId: number | null;

  editing: { kind: RefKind; item: RefItem } | null;
};

@Component({
  selector: 'app-referentiels',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './referentiels.html',
  styleUrls: ['./referentiels.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Referentiels {
  private readonly api = inject(RefService);
  private readonly fb = inject(FormBuilder);

  state: UiState = {
    tab: 'MINISTERE',
    loading: false,
    error: null,
    ministeres: [],
    regions: [],
    districts: [],
    communes: [],
    regionFilterId: null,
    districtFilterId: null,
    editing: null,
  };

  // Form create/update (Réutilisé par tous)
  readonly form = this.fb.group({
    code: this.fb.nonNullable.control('', [Validators.required]),
    nom: this.fb.nonNullable.control('', [Validators.required]),
    parentId: this.fb.control<number | null>(null),
  });

  ngOnInit(): void {
    this.bootstrap();
  }

  bootstrap(): void {
    // On charge tout ce qui est base, puis on charge districts/communes filtrés
    this.state = { ...this.state, loading: true, error: null };

    // Charger ministeres + regions en parallèle
    let done = 0;
    const finishOne = () => {
      done++;
      if (done === 2) {
        this.state = { ...this.state, loading: false };
        // load districts + communes avec filtres
        this.refreshDistricts();
        this.refreshCommunes();
      }
    };

    this.api.listMinisteres().subscribe({
      next: (list) => {
        this.state = { ...this.state, ministeres: list };
        finishOne();
      },
      error: (e) => {
        this.state = { ...this.state, error: this.humanizeHttpError(e), loading: false };
      },
    });

    this.api.listRegions().subscribe({
      next: (list) => {
        this.state = { ...this.state, regions: list };
        finishOne();
      },
      error: (e) => {
        this.state = { ...this.state, error: this.humanizeHttpError(e), loading: false };
      },
    });
  }

  setTab(tab: RefKind): void {
    this.state = { ...this.state, tab, error: null };
    this.cancelEdit();
    this.resetFormForTab(tab);
  }

  // ---------- Filters ----------
  setRegionFilter(regionId: string): void {
    const id = regionId ? Number(regionId) : null;
    this.state = { ...this.state, regionFilterId: Number.isFinite(id as number) ? id : null };
    this.refreshDistricts();
  }

  setDistrictFilter(districtId: string): void {
    const id = districtId ? Number(districtId) : null;
    this.state = { ...this.state, districtFilterId: Number.isFinite(id as number) ? id : null };
    this.refreshCommunes();
  }

  refreshDistricts(): void {
    this.state = { ...this.state, loading: true, error: null };

    this.api
      .listDistricts(this.state.regionFilterId)
      .pipe(finalize(() => (this.state = { ...this.state, loading: false })))
      .subscribe({
        next: (list) => (this.state = { ...this.state, districts: list }),
        error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
      });
  }

  refreshCommunes(): void {
    this.state = { ...this.state, loading: true, error: null };

    this.api
      .listCommunes(this.state.districtFilterId)
      .pipe(finalize(() => (this.state = { ...this.state, loading: false })))
      .subscribe({
        next: (list) => (this.state = { ...this.state, communes: list }),
        error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
      });
  }

  // ---------- CRUD ----------
  startCreate(): void {
    this.cancelEdit();
    this.resetFormForTab(this.state.tab);
  }

  startEdit(kind: RefKind, item: RefItem): void {
    this.state = { ...this.state, editing: { kind, item }, error: null };
    this.form.reset({
      code: item.code,
      nom: item.nom,
      parentId: item.parentId,
    });
    this.form.markAsPristine();
  }

  cancelEdit(): void {
    this.state = { ...this.state, editing: null };
    this.resetFormForTab(this.state.tab);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.state = { ...this.state, error: 'Champs requis manquants (code, nom).' };
      return;
    }

    const raw = this.form.getRawValue();

    const payload: RefCreateRequest = {
      code: (raw.code ?? '').toString().trim(),
      nom: (raw.nom ?? '').toString().trim(),
      parentId: raw.parentId != null ? Number(raw.parentId) : null,
    };

    // Validation locale minimale
    if (!payload.code || !payload.nom) {
      this.state = { ...this.state, error: 'code et nom sont obligatoires.' };
      return;
    }

    // parentId obligatoire uniquement pour DISTRICT/COMMUNE
    if ((this.state.tab === 'DISTRICT' || this.state.tab === 'COMMUNE') && !payload.parentId) {
      this.state = { ...this.state, error: 'parentId est obligatoire pour District/Commune.' };
      return;
    }

    this.state = { ...this.state, loading: true, error: null };

    const editing = this.state.editing;
    const obs = editing
      ? this.update(editing.kind, editing.item.id, payload)
      : this.create(this.state.tab, payload);

    obs.pipe(finalize(() => (this.state = { ...this.state, loading: false }))).subscribe({
      next: () => {
        this.cancelEdit();
        this.refreshAllByTab();
      },
      error: (e) => {
        const msg = this.humanizeHttpError(e);

        // si doublon, garde l'utilisateur sur le formulaire (ne pas reset)
        if (e?.status === 409) {
          // optionnel: focus sur code
          const codeCtrl = this.form.get('code');
          codeCtrl?.setErrors({ conflict: true });
          codeCtrl?.markAsTouched();
        }

        this.state = { ...this.state, error: msg };
      },
    });
  }

  delete(kind: RefKind, id: number): void {
    this.state = { ...this.state, loading: true, error: null };

    this.remove(kind, id)
      .pipe(finalize(() => (this.state = { ...this.state, loading: false })))
      .subscribe({
        next: () => {
          if (this.state.editing?.item.id === id) this.cancelEdit();
          this.refreshAllByTab();
        },
        error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
      });
  }

  private apiErrorMessage(err: any): string {
  // ton backend renvoie ApiError { message, fieldErrors, ... }
  const e = err?.error;
  if (!e) return 'Erreur inconnue';
  if (typeof e === 'string') return e;
  if (e.fieldErrors && typeof e.fieldErrors === 'object') {
    return Object.entries(e.fieldErrors)
      .map(([k, v]) => `${k}: ${v}`)
      .join(' | ');
  }
  return e.message ?? 'Erreur serveur';
}

  private create(kind: RefKind, payload: RefCreateRequest) {
    switch (kind) {
      case 'MINISTERE':
        return this.api.createMinistere({ code: payload.code, nom: payload.nom });
      case 'REGION':
        return this.api.createRegion({ code: payload.code, nom: payload.nom });
      case 'DISTRICT':
        return this.api.createDistrict(payload);
      case 'COMMUNE':
        return this.api.createCommune(payload);
    }
  }

  private update(kind: RefKind, id: number, payload: RefCreateRequest) {
    switch (kind) {
      case 'MINISTERE':
        return this.api.updateMinistere(id, { code: payload.code, nom: payload.nom });
      case 'REGION':
        return this.api.updateRegion(id, { code: payload.code, nom: payload.nom });
      case 'DISTRICT':
        return this.api.updateDistrict(id, payload);
      case 'COMMUNE':
        return this.api.updateCommune(id, payload);
    }
  }

  private remove(kind: RefKind, id: number) {
    switch (kind) {
      case 'MINISTERE':
        return this.api.deleteMinistere(id);
      case 'REGION':
        return this.api.deleteRegion(id);
      case 'DISTRICT':
        return this.api.deleteDistrict(id);
      case 'COMMUNE':
        return this.api.deleteCommune(id);
    }
  }

  private refreshAllByTab(): void {
    // On refresh juste ce qui est concerné (et dépendances)
    const tab = this.state.tab;

    if (tab === 'MINISTERE') {
      this.api.listMinisteres().subscribe({
        next: (list) => (this.state = { ...this.state, ministeres: list }),
        error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
      });
    } else if (tab === 'REGION') {
      this.api.listRegions().subscribe({
        next: (list) => (this.state = { ...this.state, regions: list }),
        error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
      });
    } else if (tab === 'DISTRICT') {
      this.refreshDistricts();
    } else if (tab === 'COMMUNE') {
      this.refreshCommunes();
    }
  }

  private resetFormForTab(tab: RefKind): void {
    // parentId piloté par filtre sélectionné
    if (tab === 'DISTRICT') {
      this.form.reset({ code: '', nom: '', parentId: this.state.regionFilterId });
    } else if (tab === 'COMMUNE') {
      this.form.reset({ code: '', nom: '', parentId: this.state.districtFilterId });
    } else {
      this.form.reset({ code: '', nom: '', parentId: null });
    }
    this.form.markAsPristine();
  }

  // ---------- Helpers ----------
  parentLabel(tab: RefKind): string {
    if (tab === 'DISTRICT') return 'Région (parentId)';
    if (tab === 'COMMUNE') return 'District (parentId)';
    return 'parentId';
  }

private humanizeHttpError(err: any): string {
  const status = err?.status;

  // si backend renvoie directement une string
  const raw = err?.error;
  if (typeof raw === 'string' && raw.trim()) return raw;

  const apiMsg = err?.error?.message;

    if (status === 0) return 'API inaccessible (CORS/serveur arrêté).';
    if (status === 400) return apiMsg ? String(apiMsg) : 'Bad Request (validation back).';
    if (status === 401) return 'Non authentifié (token expiré).';
    if (status === 403) return 'Accès refusé (droits insuffisants).';
    if (status === 404) return 'Ressource introuvable.';
    if (status === 409) return apiMsg ? String(apiMsg) : 'Conflit (doublon/contrainte).';
    if (apiMsg) return String(apiMsg);
    return 'Erreur serveur inattendue.';
  }
}