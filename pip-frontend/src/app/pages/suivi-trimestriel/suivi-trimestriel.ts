// ✅ src/app/pages/suivi-trimestriel/suivi-trimestriel.ts
// Version corrigée MINIMALE (on garde tout ton code, on corrige juste les points photo)

import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators, type FormGroup } from '@angular/forms';
import { finalize } from 'rxjs';

import {
  TrimestreService,
  type SuiviTrimestrielResponse,
  type SuiviTrimestrielRequest,
  type ValidationRequest,
  type PhotoTerrainResponse,
  type Trimestre,
} from '../../services/trimestre.service';

@Component({
  selector: 'app-suivi-trimestriel',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, FormsModule],
  templateUrl: './suivi-trimestriel.html',
  styleUrl: './suivi-trimestriel.scss',
})
export class SuiviTrimestriel {
  loading = false;
  saving = false;
  validating = false;
  uploading = false;
  error: string | null = null;

  projetId!: number;

  // ✅ photo preview cache + loading par photo
  photoUrlById: Record<number, string> = {};
  photoLoadingById: Record<number, boolean> = {};

  suivis: SuiviTrimestrielResponse[] = [];
  selected: SuiviTrimestrielResponse | null = null;

  photos: PhotoTerrainResponse[] = [];

  form!: FormGroup;
  validationForm!: FormGroup;

  readonly trimestres: { value: Trimestre; label: string }[] = [
    { value: 'T1', label: 'T1' },
    { value: 'T2', label: 'T2' },
    { value: 'T3', label: 'T3' },
    { value: 'T4', label: 'T4' },
  ];

  photoCommentaire = '';
  fileToUpload: File | null = null;

  constructor(
    private route: ActivatedRoute,
    private fb: FormBuilder,
    private trimestresSvc: TrimestreService
  ) {
    this.form = this.fb.group({
      annee: [new Date().getFullYear(), [Validators.required, Validators.min(2000), Validators.max(2100)]],
      trimestre: ['T1', [Validators.required]],
      tauxAvancement: [0, [Validators.required, Validators.min(0), Validators.max(100)]],
      commentaire: ['', [Validators.maxLength(2000)]],
    });

    this.validationForm = this.fb.group({
      valide: [true as boolean, [Validators.required]],
      commentaireValidation: ['' as string],
    });

    this.init();
  }

  private init(): void {
    const pidStr =
      this.route.snapshot.paramMap.get('projetId') ??
      this.route.snapshot.paramMap.get('id');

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

    this.trimestresSvc
      .listByProjet(this.projetId)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: (list) => {
          this.suivis = Array.isArray(list) ? list : [];
          if (this.selected) {
            const match = this.suivis.find((x) => x.id === this.selected!.id) ?? null;
            this.select(match);
          }
        },
        error: (e) => (this.error = this.extractError(e, 'Chargement trimestres impossible.')),
      });
  }

  newSuivi(): void {
    this.selected = null;
    this.photos = [];
    this.clearAllPhotoPreviews(); // ✅ évite de garder des blobs en mémoire
    this.form.reset({
      trimestre: 'T1',
      tauxAvancement: 0,
      commentaire: '',
    });
    this.validationForm.reset({
      valide: true,
      commentaireValidation: '',
    });
  }

  // =========================
  // ✅ PHOTO PREVIEW (JWT-safe)
  // =========================

  loadPhotoPreview(photoId: number): void {
    if (!photoId) return;

    // Si déjà chargé => ne refait pas la requête
    if (this.photoUrlById[photoId]) return;

    // en cours
    if (this.photoLoadingById[photoId]) return;

    this.photoLoadingById[photoId] = true;

    // ✅ IMPORTANT: nécessite une méthode downloadPhotoBlob(photoId) dans TrimestreService
    this.trimestresSvc.downloadPhotoBlob(photoId).subscribe({
      next: (blob) => {
        // remplace proprement
        this.revokePhotoUrl(photoId);
        this.photoUrlById[photoId] = URL.createObjectURL(blob);
        this.photoLoadingById[photoId] = false;
      },
      error: (e) => {
        this.photoLoadingById[photoId] = false;
        this.error = this.extractError(e, 'Chargement photo impossible.');
      },
    });
  }

  openPhoto(url: string): void {
    if (!url) return;
    window.open(url, '_blank', 'noopener');
  }

  deletePhoto(photoId: number): void {
    if (!photoId) return;
    if (!confirm('Supprimer cette photo ?')) return;

    // ✅ IMPORTANT: nécessite une méthode deletePhoto(photoId) dans TrimestreService
    this.trimestresSvc.deletePhoto(photoId).subscribe({
      next: () => {
        this.photos = (this.photos || []).filter((p: any) => p.id !== photoId);
        this.revokePhotoUrl(photoId);
        delete this.photoLoadingById[photoId];
      },
      error: (e) => {
        this.error = this.extractError(e, 'Suppression photo impossible.');
      },
    });
  }

  private revokePhotoUrl(photoId: number): void {
    const old = this.photoUrlById[photoId];
    if (old) {
      try { URL.revokeObjectURL(old); } catch {}
    }
    delete this.photoUrlById[photoId];
  }

  private clearAllPhotoPreviews(): void {
    Object.keys(this.photoUrlById).forEach((k) => this.revokePhotoUrl(Number(k)));
    this.photoLoadingById = {};
  }

  // ✅ Angular appelle ngOnDestroy() même sans implements OnDestroy
  ngOnDestroy(): void {
    this.clearAllPhotoPreviews();
  }

  // =========================
  // FIN PHOTO
  // =========================

  select(s: SuiviTrimestrielResponse | null): void {
    this.selected = s;
    this.photos = [];
    this.clearAllPhotoPreviews(); // ✅ important: change de suivi => purge previews
    if (!s) return;

    this.form.patchValue({
      trimestre: s.trimestre,
      tauxAvancement: s.tauxAvancement ?? 0,
      commentaire: s.commentaire ?? '',
    });

    this.validationForm.patchValue({
      valide: (s.valide ?? true) as boolean,
      commentaireValidation: s.commentaireValidation ?? '',
    });

    this.loadPhotos(s.id);
  }

  private loadPhotos(suiviId: number): void {
    this.trimestresSvc.listPhotos(suiviId).subscribe({
      next: (p) => (this.photos = Array.isArray(p) ? p : []),
      error: () => (this.photos = []),
    });
  }

  submit(): void {
    this.error = null;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v: any = this.form.getRawValue();

    const payload: any = {
      annee: Number(v.annee),

      trimestre: v.trimestre,
      tauxAvancement: Number(v.tauxAvancement),
      commentaire: (v.commentaire ?? '').trim(),

      // compat éventuelle
      avancement: Number(v.tauxAvancement),
      observation: (v.commentaire ?? '').trim(),
    };

    this.saving = true;

    const req$ = this.selected
      ? this.trimestresSvc.update(this.selected.id, payload)
      : this.trimestresSvc.create(this.projetId, payload);

    req$.pipe(finalize(() => (this.saving = false))).subscribe({
      next: (saved) => {
        this.reload();
        this.select(saved);
      },
      error: (e) => {
        console.error('TRIMESTRE 400 payload=', payload, 'err=', e);
        this.error = this.extractError(e, 'Enregistrement impossible.');
      },
    });
  }

  removeSelected(): void {
    if (!this.selected) return;
    if (!confirm('Supprimer ce suivi trimestriel ?')) return;

    this.loading = true;
    this.error = null;

    this.trimestresSvc
      .delete(this.selected.id)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: () => {
          this.selected = null;
          this.photos = [];
          this.clearAllPhotoPreviews(); // ✅ purge
          this.reload();
        },
        error: (e) => (this.error = this.extractError(e, 'Suppression impossible.')),
      });
  }

  validateSelected(): void {
    if (!this.selected) return;

    if (this.validationForm.invalid) {
      this.validationForm.markAllAsTouched();
      return;
    }

    const v = this.validationForm.getRawValue() as any;
    const payload: ValidationRequest = {
      valide: !!v.valide,
      commentaireValidation:
        typeof v.commentaireValidation === 'string' && v.commentaireValidation.trim()
          ? v.commentaireValidation.trim()
          : null,
    };

    this.validating = true;
    this.error = null;

    this.trimestresSvc
      .validate(this.selected.id, payload)
      .pipe(finalize(() => (this.validating = false)))
      .subscribe({
        next: (saved) => {
          this.reload();
          this.select(saved);
        },
        error: (e) => (this.error = this.extractError(e, 'Validation impossible.')),
      });
  }

  onFileChange(ev: Event): void {
    const input = ev.target as HTMLInputElement;
    this.fileToUpload = input?.files?.length ? input.files[0] : null;
  }

  uploadPhoto(): void {
    if (!this.selected) return;
    if (!this.fileToUpload) {
      this.error = 'Choisis un fichier image.';
      return;
    }

    this.uploading = true;
    this.error = null;

    this.trimestresSvc
      .uploadPhoto(this.selected.id, this.fileToUpload, this.photoCommentaire)
      .pipe(finalize(() => (this.uploading = false)))
      .subscribe({
        next: () => {
          this.fileToUpload = null;
          this.photoCommentaire = '';
          this.loadPhotos(this.selected!.id);
        },
        error: (e) => (this.error = this.extractError(e, 'Upload photo impossible.')),
      });
  }

  // ✅ ton template utilise downloadUrl(p.id) => garde
  downloadUrl(photoId: number): string {
    return this.trimestresSvc.photoDownloadUrl(photoId);
  }

  private extractError(e: any, fallback: string): string {
    return String(e?.error?.message || e?.error?.error || e?.message || fallback);
  }
}