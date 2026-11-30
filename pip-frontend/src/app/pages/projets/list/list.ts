import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { ProjetService } from '../../../services/projet.service';
import { AuthService } from '../../../services/auth.service';
import type { ProjetResponse } from '../../../models/projet.model';
import type { RoleName } from '../../../constants/roles';

type Row = {
  id: number;
  code: string;
  intitule: string;
  region: string;
  statut: string;
  budget: string;
};

@Component({
  selector: 'app-projet-list',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './list.html',
  styleUrl: './list.scss',
})
export class List implements OnInit {
  loading = true;
  error: string | null = null;
  empty = false;

  rows: Row[] = [];
  total = 0;

  constructor(
    private projetApi: ProjetService,
    private auth: AuthService,
    private router: Router
  ) {}

  get role(): RoleName | null {
    return this.auth.snapshot.role;
  }

  get canCreate(): boolean {
    return this.role === 'ADMIN' || this.role === 'MINISTERE';
  }

  ngOnInit(): void {
    this.load();
  }

  reload(): void {
    this.load();
  }

  goCreate(): void {
    this.router.navigateByUrl('/projets/nouveau');
  }

  goDetails(id: number): void {
    this.router.navigate(['/projets', id]);
  }

  private load(): void {
    this.loading = true;
    this.error = null;
    this.empty = false;

    const role = this.role;
    const ministereId =
      role === 'MINISTERE' ? this.auth.snapshot.ministereId : null;

    this.projetApi
      .list({ ministereId })
      .subscribe({
        next: (data: ProjetResponse[]) => {
          this.loading = false;

          const list = (data ?? []).slice().sort((a, b) => (b.id ?? 0) - (a.id ?? 0));
          this.total = list.length;

          if (list.length === 0) {
            this.empty = true;
            this.rows = [];
            return;
          }

          this.rows = list.map((p) => ({
            id: p.id,
            code: `PIP-${String(p.id).padStart(3, '0')}`,
            intitule: p.intitule ?? '—',
            region: p.regionNom ?? '—',
            statut: p.statut ?? '—',
            budget: this.money(Number(p.budgetInitial ?? 0)),
          }));
        },
        error: (e) => {
          this.loading = false;
          this.rows = [];
          this.total = 0;
          this.empty = true;
          this.error = String(e?.error?.message || e?.error?.error || 'Erreur chargement projets');
        },
      });
  }

  private money(v: number): string {
    if (v === null || v === undefined || Number.isNaN(v)) return '—';
    const n = Number(v);
    const abs = Math.abs(n);

    if (abs >= 1_000_000_000) {
      const md = n / 1_000_000_000;
      return `${md.toLocaleString('fr-FR', { maximumFractionDigits: 2 })} Md Ar`;
    }

    if (abs >= 1_000_000) {
      const m = n / 1_000_000;
      return `${m.toLocaleString('fr-FR', { maximumFractionDigits: 2 })} M Ar`;
    }

    return `${Math.round(n).toLocaleString('fr-FR')} Ar`;
  }
}