import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { JournalService } from '../../services/journal.service';
import type { JournalMetier } from '../../models/journal.model';
import type { Page } from '../../models/page.model';

type Mode = 'ALL' | 'ENTITY';

type UiState = {
  loading: boolean;
  error: string | null;
  page: Page<JournalMetier> | null;
  mode: Mode;
};

@Component({
  selector: 'app-journal',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './journal.html',
  styleUrls: ['./journal.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Journal {
  private readonly service = inject(JournalService);
  private readonly fb = inject(FormBuilder);

  readonly formAll = this.fb.group({
    actor: this.fb.nonNullable.control(''),
    size: this.fb.nonNullable.control(20),
  });

  readonly formEntity = this.fb.group({
    type: this.fb.nonNullable.control('PROJET', { validators: [Validators.required] }),
    id: this.fb.nonNullable.control(1, { validators: [Validators.required, Validators.min(1)] }),
    size: this.fb.nonNullable.control(20),
  });

  state: UiState = {
    loading: false,
    error: null,
    page: null,
    mode: 'ALL',
  };

  ngOnInit(): void {
    this.refresh(0);
  }

  setMode(mode: Mode): void {
    this.state = { ...this.state, mode, page: null, error: null };
    this.refresh(0);
  }

  refresh(pageIndex: number): void {
    this.state = { ...this.state, loading: true, error: null };

    const mode = this.state.mode;

    const obs =
      mode === 'ALL'
        ? this.service.page({ page: pageIndex, size: this.formAll.getRawValue().size, actor: this.formAll.getRawValue().actor })
        : this.service.pageByEntity({
            type: this.formEntity.getRawValue().type,
            id: Number(this.formEntity.getRawValue().id),
            page: pageIndex,
            size: this.formEntity.getRawValue().size,
          });

    obs.pipe(finalize(() => (this.state = { ...this.state, loading: false }))).subscribe({
      next: (p) => (this.state = { ...this.state, page: p }),
      error: (e) => (this.state = { ...this.state, error: this.humanizeHttpError(e) }),
    });
  }

  prev(): void {
    const p = this.state.page;
    if (!p || p.first) return;
    this.refresh(p.number - 1);
  }

  next(): void {
    const p = this.state.page;
    if (!p || p.last) return;
    this.refresh(p.number + 1);
  }

  private humanizeHttpError(err: any): string {
    const status = err?.status;
    const apiMsg = err?.error?.message;
    if (status === 0) return 'API inaccessible (CORS/serveur arrêté).';
    if (status === 401) return 'Non authentifié (token expiré).';
    if (status === 403) return 'Accès refusé (droits insuffisants).';
    if (apiMsg) return String(apiMsg);
    return 'Erreur serveur inattendue.';
  }
}