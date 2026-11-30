import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

export type TableColumn<T> = {
  key: keyof T;
  label: string;
};

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './data-table.html',
  styleUrl: './data-table.scss',
})
export class DataTable<T extends Record<string, any>> {
  @Input({ required: true }) title!: string;
  @Input({ required: true }) columns!: TableColumn<T>[];
  @Input({ required: true }) rows!: T[];

  // ✅ nouveau : permet un lien cliquable par ligne
  @Input() rowLink?: (row: T) => string;

  // ✅ nouveau : ouvre en nouvel onglet (utile pour garder dashboard)
  @Input() openInNewTab: boolean = true;

  trackByIndex = (_: number, __: any) => _;

  onRowClick(row: T, ev: MouseEvent): void {
    if (!this.rowLink) return;

    // si l'utilisateur sélectionne du texte ou clique sur un vrai <a> dans le tableau => on ne force pas
    const target = ev.target as HTMLElement | null;
    if (target?.closest('a, button, input, textarea, select, label')) return;

    const url = this.rowLink(row);
    if (!url) return;

    if (this.openInNewTab) {
      window.open(url, '_blank', 'noopener');
    } else {
      window.location.href = url;
    }
  }

  cell(row: T, col: TableColumn<T>): string {
    const v = row[col.key];
    if (v === null || v === undefined) return '—';
    return String(v);
  }
}