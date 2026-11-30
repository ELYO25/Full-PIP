import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { LogsService } from '../../services/logs.service';
import type { AuditLog } from '../../models/audit-log.model';
import type { Page } from '../../models/page.model';

type UiState = {
  loading: boolean;
  error: string | null;
  page: Page<AuditLog> | null;
};

@Component({
  selector: 'app-logs',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './logs.html',
  styleUrls: ['./logs.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Logs {
  private readonly service = inject(LogsService);
  private readonly fb = inject(FormBuilder);

  readonly form = this.fb.group({
    username: this.fb.nonNullable.control(''),
    size: this.fb.nonNullable.control(20),
  });

  state: UiState = {
    loading: false,
    error: null,
    page: null,
  };

  ngOnInit(): void {
    this.refresh(0);
  }

  refresh(pageIndex: number): void {
    const { username, size } = this.form.getRawValue();

    this.state = { ...this.state, loading: true, error: null };

    this.service
      .page({ page: pageIndex, size, username })
      .pipe(finalize(() => (this.state = { ...this.state, loading: false })))
      .subscribe({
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