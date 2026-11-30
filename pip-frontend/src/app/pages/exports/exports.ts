import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ExportsService } from '../../services/export.service';

type Format = 'XLSX' | 'CSV';

@Component({
  selector: 'app-exports',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './exports.html',
})
export class Exports {

  format: Format = 'XLSX';
  loading = false;
  error: string | null = null;

  constructor(private exportsService: ExportsService) {}

  downloadProjets(): void {
    this.loading = true;
    this.error = null;

    const request$ =
      this.format === 'XLSX'
        ? this.exportsService.exportProjetsXlsx()
        : this.exportsService.exportProjetsCsv();

    request$.subscribe({
      next: (blob) => {
        const filename = this.format === 'XLSX'
          ? 'projets.xlsx'
          : 'projets.csv';

        this.exportsService.download(blob, filename);
        this.loading = false;
      },
      error: (e) => {
        this.error = this.extractErrorMessage(e);
        this.loading = false;
      }
    });
  }

  private extractErrorMessage(err: any): string {
    if (!err) return 'Erreur inconnue';

    if (err.error?.message) return err.error.message;
    if (typeof err.error === 'string') return err.error;

    if (err.status === 403) return 'Accès refusé (droits insuffisants).';
    if (err.status === 401) return 'Non authentifié.';
    if (err.status === 404) return 'Endpoint export introuvable.';
    if (err.status === 500) return 'Erreur serveur export.';

    return 'Export échoué.';
  }
}