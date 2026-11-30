import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ProjetService } from '../../../services/projet.service';
import { AuthService } from '../../../services/auth.service';
import type { ProjetResponse } from '../../../models/projet.model';
import type { RoleName } from '../../../constants/roles';

@Component({
  selector: 'app-projet-details',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './details.html',
  styleUrl: './details.scss',
})
export class Details implements OnInit {
  loading = true;
  deleting = false;
  error: string | null = null;

  id!: number;
  projet: ProjetResponse | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private projetApi: ProjetService,
    private auth: AuthService
  ) {}

  get role(): RoleName | null {
    return this.auth.snapshot.role;
  }

  get canEdit(): boolean {
    return this.role === 'ADMIN' || this.role === 'MINISTERE';
  }

  get canDelete(): boolean {
    return this.role === 'ADMIN';
  }

  ngOnInit(): void {
    const rawId = this.route.snapshot.paramMap.get('id');
    const id = Number(rawId);

    if (!rawId || Number.isNaN(id)) {
      this.loading = false;
      this.error = 'ID projet invalide.';
      return;
    }

    this.id = id;
    this.load();
  }

  reload(): void {
    this.load();
  }

  goBack(): void {
    this.router.navigateByUrl('/projets');
  }

  goEdit(): void {
    this.router.navigateByUrl(`/projets/${this.id}/modifier`);
  }

  confirmDelete(): void {
    if (!this.canDelete) return;

    const ok = window.confirm('Supprimer ce projet ? Cette action est irréversible.');
    if (!ok) return;

    this.deleting = true;
    this.projetApi.delete(this.id).subscribe({
      next: () => {
        this.deleting = false;
        this.router.navigateByUrl('/projets');
      },
      error: (e) => {
        this.deleting = false;
        this.error = String(e?.error?.message || e?.error?.error || 'Suppression impossible.');
      },
    });
  }

  private load(): void {
    this.loading = true;
    this.error = null;
    this.projet = null;

    this.projetApi.getById(this.id).subscribe({
      next: (p) => {
        this.loading = false;
        this.projet = p;
      },
      error: (e) => {
        this.loading = false;
        this.error = String(e?.error?.message || e?.error?.error || 'Projet introuvable.');
      },
    });
  }

  money(v?: number | null): string {
    if (v === null || v === undefined || Number.isNaN(Number(v))) return '—';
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

  coord(v?: number | null): string {
    if (v === null || v === undefined || Number.isNaN(Number(v))) return '—';
    return Number(v).toFixed(6);
  }
}