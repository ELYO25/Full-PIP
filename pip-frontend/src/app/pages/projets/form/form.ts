import { CommonModule } from '@angular/common';
import { Component, computed, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators, type FormGroup } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, finalize, forkJoin, of, switchMap, tap, take } from 'rxjs';

import { ProjetService } from '../../../services/projet.service';
import { RefService } from '../../../services/ref.service';

import type { ProjetRequest, ProjetResponse, StatutProjet } from '../../../models/projet.model';
import type { RefResponse } from '../../../models/ref.model';

@Component({
  selector: 'app-projet-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './form.html',
  styleUrl: './form.scss',
})
export class Form {
  loading = false;
  saving = false;
  error: string | null = null;

  ministeres: RefResponse[] = [];
  regions: RefResponse[] = [];
  districts: RefResponse[] = [];
  communes: RefResponse[] = [];

  readonly statuts: { value: StatutProjet; label: string }[] = [
    { value: 'EN_COURS', label: 'En cours' },
    { value: 'SUSPENDU', label: 'Suspendu' },
    { value: 'ABANDONNE', label: 'Abandonné' },
    { value: 'ACHEVE', label: 'Achevé' },
  ];

  private readonly idSig = signal<number | null>(null);
  readonly isEdit = computed(() => this.idSig() !== null);

  form!: FormGroup;

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private projets: ProjetService,
    private refs: RefService
  ) {
    this.form = this.fb.group({
      intitule: ['', [Validators.required, Validators.maxLength(200)]],
      description: ['', [Validators.maxLength(2000)]],
      statut: ['EN_COURS' as StatutProjet, [Validators.required]],
      budgetInitial: [null as number | null],
      dateDebutPrevue: [null as string | null],
      dateFinPrevue: [null as string | null],
      latitude: [null as number | null],
      longitude: [null as number | null],

      ministereId: [null as number | null],
      regionId: [null as number | null],
      districtId: [null as number | null],
      communeId: [null as number | null],
    });

    this.bindCascades();
    this.boot();
  }

  private boot(): void {
    this.loading = true;
    this.error = null;

    this.route.paramMap
      .pipe(
        take(1),
        switchMap((pm) => {
          const idStr = pm.get('id');
          const idNum = idStr ? Number(idStr) : null;
          const safeId = idStr && Number.isFinite(idNum) ? (idNum as number) : null;
          this.idSig.set(safeId);

          const baseRefs$ = forkJoin({
            ministeres: this.refs.ministeres().pipe(
              take(1),
              catchError(() => of([] as RefResponse[]))
            ),
            regions: this.refs.regions().pipe(
              take(1),
              catchError(() => of([] as RefResponse[]))
            ),
          }).pipe(
            tap((r) => {
              this.ministeres = r.ministeres ?? [];
              this.regions = r.regions ?? [];
            })
          );

          // CREATE
          if (!safeId) return baseRefs$;

          // EDIT
          return forkJoin({
            _refs: baseRefs$,
            p: this.projets.getById(safeId).pipe(take(1)),
          }).pipe(
            tap(({ p }) => {
              this.patchFromProjet(p);

              const regionId = p.regionId ?? null;
              const districtId = p.districtId ?? null;

              this.loadDistricts(regionId, districtId);
              this.loadCommunes(districtId, p.communeId ?? null);
            })
          );
        }),
        finalize(() => (this.loading = false))
      )
      .subscribe({
        next: () => {},
        error: (e) => {
          console.error('PROJET FORM boot() error:', e);
          this.error = this.extractError(e, 'Chargement impossible.');
          this.loading = false; // double sécurité
        },
      });
  }

  private bindCascades(): void {
    this.form.get('regionId')!.valueChanges.subscribe((regionId: number | null) => {
      this.form.get('districtId')!.setValue(null);
      this.form.get('communeId')!.setValue(null);
      this.communes = [];
      this.loadDistricts(regionId ?? null, null);
    });

    this.form.get('districtId')!.valueChanges.subscribe((districtId: number | null) => {
      this.form.get('communeId')!.setValue(null);
      this.loadCommunes(districtId ?? null, null);
    });
  }

  private loadDistricts(regionId: number | null, preselectDistrictId: number | null): void {
    if (!regionId) {
      this.districts = [];
      return;
    }
    this.refs.districts(regionId).pipe(take(1)).subscribe({
      next: (list) => {
        this.districts = list ?? [];
        if (preselectDistrictId != null) this.form.get('districtId')!.setValue(preselectDistrictId);
      },
      error: () => (this.districts = []),
    });
  }

  private loadCommunes(districtId: number | null, preselectCommuneId: number | null): void {
    if (!districtId) {
      this.communes = [];
      return;
    }
    this.refs.communes(districtId).pipe(take(1)).subscribe({
      next: (list) => {
        this.communes = list ?? [];
        if (preselectCommuneId != null) this.form.get('communeId')!.setValue(preselectCommuneId);
      },
      error: () => (this.communes = []),
    });
  }

  private patchFromProjet(p: ProjetResponse): void {
    this.form.patchValue({
      intitule: p.intitule ?? '',
      description: p.description ?? '',
      statut: (p.statut ?? 'EN_COURS') as StatutProjet,
      budgetInitial: p.budgetInitial ?? null,
      dateDebutPrevue: p.dateDebutPrevue ?? null,
      dateFinPrevue: p.dateFinPrevue ?? null,
      latitude: p.latitude ?? null,
      longitude: p.longitude ?? null,

      ministereId: p.ministereId ?? null,
      regionId: p.regionId ?? null,
      districtId: p.districtId ?? null,
      communeId: p.communeId ?? null,
    });
  }

  submit(): void {
    this.error = null;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const id = this.idSig();
    const payload = this.toPayload();

    this.saving = true;

    const req$ = id ? this.projets.update(id, payload) : this.projets.create(payload);

    req$.pipe(finalize(() => (this.saving = false))).subscribe({
      next: (saved) => this.router.navigateByUrl(`/projets/${saved.id}`),
      error: (e) => (this.error = this.extractError(e, 'Enregistrement impossible.')),
    });
  }

  private toPayload(): ProjetRequest {
    const v: any = this.form.getRawValue();
    const cleanStr = (s: any) => (typeof s === 'string' && s.trim() === '' ? null : s);

    return {
      intitule: String(v.intitule ?? '').trim(),
      description: cleanStr(v.description),

      statut: v.statut ?? 'EN_COURS',
      budgetInitial: v.budgetInitial ?? null,

      dateDebutPrevue: cleanStr(v.dateDebutPrevue),
      dateFinPrevue: cleanStr(v.dateFinPrevue),

      latitude: v.latitude ?? null,
      longitude: v.longitude ?? null,

      ministereId: v.ministereId ?? null,
      regionId: v.regionId ?? null,
      districtId: v.districtId ?? null,
      communeId: v.communeId ?? null,
    };
  }

  private extractError(e: any, fallback: string): string {
    return String(e?.error?.message || e?.error?.error || e?.message || fallback);
  }
}