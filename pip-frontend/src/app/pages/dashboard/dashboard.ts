import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { ChartConfiguration } from 'chart.js';

import { KpiCard } from '../../shared/ui/kpi-card/kpi-card';
import { DataTable, type TableColumn } from '../../shared/ui/data-table/data-table';
import { AppChart } from '../../shared/ui/chart/chart';

import { DashboardService } from '../../services/dashboard.service';
import { AuthService } from '../../services/auth.service';
import { ProjetService } from '../../services/projet.service';

import type { ProjetResponse, StatutProjet } from '../../models/projet.model';
import type {
  DashboardKpiResponse,
  DashboardRegionKpiResponse,
  DashboardMinistereKpiResponse,
  DashboardStatutCountResponse,
} from '../../models/dashboard.model';
import { RouterLink } from '@angular/router';

type ProjetRow = { code: string; intitule: string; region: string; statut: string; budget: string; go: string };
type MinistereRow = { ministere: string; projets: number; engage: string; paye: string; avancement: string };

// ✅ new: risque (basé sur règles locales front tant que pas d'API risk)
  type RiskRow = { code: string; intitule: string; region: string; statut: StatutProjet; avancement: string; risque: string; go: string };

// ✅ new: qualité des données (audit SI)
type DataQualityRow = { indicateur: string; valeur: string; action: string };

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, KpiCard, DataTable, AppChart,RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  error: string | null = null;

  loadingProjets = true;
  emptyProjets = false;

  loadingKpis = true;
  loadingStatut = true;
  loadingRegions = true;
  loadingMinisteres = false;

  emptyKpis = false;
  emptyStatut = false;
  emptyRegions = false;
  emptyMinisteres = false;

  // ✅ risques
  loadingRisques = true;
  emptyRisques = false;
  riskRows: RiskRow[] = [];

  // ✅ data quality
  loadingQuality = true;
  qualityRows: DataQualityRow[] = [];

  // KPI cards (UI)
  kpisUi: { title: string; value: string | number; subtitle: string; icon: string }[] = [
    { title: 'Projets', value: '—', subtitle: 'Total projets', icon: '📁' },
    { title: 'En cours', value: '—', subtitle: 'Statut EN_COURS', icon: '🚧' },
    { title: 'Budget engagé', value: '—', subtitle: 'Somme engagée', icon: '💰' },
    { title: 'Avancement moyen', value: '—', subtitle: 'Dernier suivi (%)', icon: '📈' },
  ];

  // Table projets récents
  projetColumns: TableColumn<ProjetRow>[] = [
    { key: 'code', label: 'Code' },
    { key: 'intitule', label: 'Projet' },
    { key: 'region', label: 'Région' },
    { key: 'statut', label: 'Statut' },
    { key: 'budget', label: 'Budget' },
    { key: 'go', label: '' },
  ];
  projetRows: ProjetRow[] = [];

  // ✅ Table projets à risque
  riskColumns: TableColumn<RiskRow>[] = [
    { key: 'code', label: 'Code' },
    { key: 'intitule', label: 'Projet' },
    { key: 'region', label: 'Région' },
    { key: 'statut', label: 'Statut' },
    { key: 'avancement', label: 'Avancement' },
    { key: 'risque', label: 'Risque' },
    { key: 'go', label: '' },
    ];
  // ✅ Table qualité des données
  qualityColumns: TableColumn<DataQualityRow>[] = [
    { key: 'indicateur', label: 'Indicateur' },
    { key: 'valeur', label: 'Valeur' },
    { key: 'action', label: 'Action recommandée' },
  ];

  // Table ministere (ADMIN only)
  ministereColumns: TableColumn<MinistereRow>[] = [
    { key: 'ministere', label: 'Ministère' },
    { key: 'projets', label: 'Projets' },
    { key: 'engage', label: 'Engagé' },
    { key: 'paye', label: 'Payé' },
    { key: 'avancement', label: 'Avancement' },
  ];
  ministereRows: MinistereRow[] = [];

  // Charts
  statutDonut: ChartConfiguration = {
    type: 'doughnut',
    data: { labels: [], datasets: [{ label: 'Statut', data: [] }] },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: true } } },
  };

  regionBar: ChartConfiguration = {
    type: 'bar',
    data: { labels: [], datasets: [{ label: 'Budget initial (Ar)', data: [] }] },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: true } },
      scales: { y: { beginAtZero: true } },
    },
  };

  constructor(
    private dashboardApi: DashboardService,
    private auth: AuthService,
    private projetApi: ProjetService
  ) {}

  get isAdmin(): boolean {
    return this.auth.snapshot.role === 'ADMIN';
  }

  ngOnInit(): void {
    this.load();
  }

  riskRowLink = (row: RiskRow) => `/projets/${this.parseIdFromCode(row.code)}`;
  projetRowLink = (row: ProjetRow) => `/projets/${this.parseIdFromCode(row.code)}`;

  private load(): void {
    this.error = null;

    this.loadingKpis = true;
    this.loadingStatut = true;
    this.loadingRegions = true;
    this.loadingMinisteres = this.isAdmin;

    this.emptyKpis = false;
    this.emptyStatut = false;
    this.emptyRegions = false;
    this.emptyMinisteres = false;

    // risques + qualité
    this.loadingRisques = true;
    this.emptyRisques = false;
    this.riskRows = [];

    this.loadingQuality = true;
    this.qualityRows = [];

    // 1) KPIs
    this.dashboardApi.kpis().subscribe({
      next: (kpi) => {
        this.loadingKpis = false;
        if (!kpi || (kpi.totalProjets ?? 0) === 0) {
          this.emptyKpis = true;
          return;
        }
        this.applyKpis(kpi);
      },
      error: (e) => {
        this.loadingKpis = false;
        this.error = this.extractError(e);
      },
    });

    // 2) Donut statut
    this.dashboardApi.byStatut().subscribe({
      next: (rows) => {
        this.loadingStatut = false;
        if (!rows || rows.length === 0) {
          this.emptyStatut = true;
          return;
        }
        this.applyStatut(rows);
      },
      error: (e) => {
        this.loadingStatut = false;
        this.emptyStatut = true;
        if (!this.error) this.error = this.extractError(e);
      },
    });

    // 3) Bar régions (on garde)
    this.dashboardApi.byRegionTop(10).subscribe({
      next: (rows) => {
        this.loadingRegions = false;

        const clean = (rows ?? [])
          .map((r) => {
            const name = (r as any).regionNom ?? null;
            const total = (r as any).budgetInitialTotal ?? null;
            const n = Number(total);
            return {
              regionNom: name ? String(name) : null,
              budgetInitialTotal: Number.isFinite(n) ? n : null,
            };
          })
          .filter((x) => !!x.regionNom && x.budgetInitialTotal !== null) as DashboardRegionKpiResponse[];

        if (clean.length === 0) {
          this.emptyRegions = true;
          this.regionBar = {
            type: 'bar',
            data: { labels: [], datasets: [{ label: 'Budget initial (Ar)', data: [] }] },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              plugins: { legend: { display: true } },
              scales: { y: { beginAtZero: true } },
            },
          };
          return;
        }

        this.emptyRegions = false;
        this.applyRegions(clean);
      },
      error: (e) => {
        this.loadingRegions = false;
        this.emptyRegions = true;
        if (!this.error) this.error = this.extractError(e);
      },
    });

    // 4) Top ministères (ADMIN only)
    if (this.isAdmin) {
      this.dashboardApi.byMinistereTop(10).subscribe({
        next: (rows) => {
          this.loadingMinisteres = false;
          if (!rows || rows.length === 0) {
            this.emptyMinisteres = true;
            return;
          }
          this.applyMinisteres(rows);
        },
        error: (e) => {
          this.loadingMinisteres = false;
          this.emptyMinisteres = true;
          if (!this.error) this.error = this.extractError(e);
        },
      });
    }

    // 5) Projets (1 seul call) => récents + risques + qualité
    this.loadingProjets = true;
    this.emptyProjets = false;

    this.projetApi.list().subscribe({
      next: (rows: ProjetResponse[]) => {
        this.loadingProjets = false;

        const all = rows ?? [];

        // récents
        const recent = all
          .slice()
          .sort((a, b) => (b.id ?? 0) - (a.id ?? 0))
          .slice(0, 5);

        if (recent.length === 0) {
          this.emptyProjets = true;
          this.projetRows = [];
        } else {
        this.projetRows = recent.map((p) => ({
          code: `PIP-${String(p.id).padStart(3, '0')}`,
          intitule: p.intitule ?? '—',
          region: p.regionNom ?? '—',
          statut: p.statut ?? '—',
          budget: this.money(Number(p.budgetInitial ?? 0)),
          go: '↗',
        }));
        }

        // ✅ risques + qualité (calcul local)
        this.applyRisques(all);
        this.applyDataQuality(all);
      },
      error: (e) => {
        this.loadingProjets = false;
        this.emptyProjets = true;
        this.projetRows = [];

        this.loadingRisques = false;
        this.emptyRisques = true;
        this.riskRows = [];

        this.loadingQuality = false;
        this.qualityRows = [];

        if (!this.error) this.error = this.extractError(e);
      },
    });
  }

  private parseIdFromCode(code: string): number {
    // "PIP-001" => 1
    const n = Number(code.replace('PIP-', ''));
    return Number.isFinite(n) ? n : 0;
  }

  private applyKpis(k: DashboardKpiResponse): void {
    const totalProjets = k.totalProjets ?? 0;
    const projetsEnCours = k.projetsEnCours ?? 0;
    const projetsAcheves = k.projetsAcheves ?? 0;
    const projetsSuspendus = k.projetsSuspendus ?? 0;

    const budgetEngage = k.budgetEngageTotal ?? 0;
    const budgetPaye = k.budgetPayeTotal ?? 0;

    const avancement = k.avancementMoyen ?? 0;
    const suivisValides = k.suivisValidesTotal ?? 0;

    this.kpisUi = [
      { title: 'Projets', value: totalProjets, subtitle: `Achevés: ${projetsAcheves}`, icon: '📁' },
      { title: 'En cours', value: projetsEnCours, subtitle: `Suspendus: ${projetsSuspendus}`, icon: '🚧' },
      { title: 'Budget engagé', value: this.money(budgetEngage), subtitle: `Payé: ${this.money(budgetPaye)}`, icon: '💰' },
      { title: 'Avancement moyen', value: `${Math.round(avancement)}%`, subtitle: `Suivis valides: ${suivisValides}`, icon: '📈' },
    ];
  }

  private applyStatut(rows: DashboardStatutCountResponse[]): void {
    const labels = rows.map((r) => (r as any).statut as string);
    const data = rows.map((r) => Number((r as any).count ?? 0));

    this.statutDonut = {
      type: 'doughnut',
      data: { labels, datasets: [{ label: 'Répartition par statut', data }] },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: true } } },
    };
  }

  private applyRegions(rows: DashboardRegionKpiResponse[]): void {
    const labels = rows.map((r: any) => String(r.regionNom ?? '—'));
    const data = rows.map((r: any) => Math.round(Number(r.budgetInitialTotal ?? 0)));

    this.regionBar = {
      type: 'bar',
      data: { labels, datasets: [{ label: 'Budget initial (Ar)', data }] },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: true } },
        scales: { y: { beginAtZero: true } },
      },
    };
  }

  private applyMinisteres(rows: DashboardMinistereKpiResponse[]): void {
    this.ministereRows = (rows ?? []).map((m: any) => ({
      ministere: m.ministereNom ?? '—',
      projets: Number(m.totalProjets ?? 0),
      engage: this.money(Number(m.budgetEngageTotal ?? 0)),
      paye: this.money(Number(m.budgetPayeTotal ?? 0)),
      avancement: `${Math.round(Number(m.avancementMoyen ?? 0))}%`,
    }));
  }

  // ✅ Règle demandée: "à risque si taux < 15%"
  // Comme ProjetResponse n'a pas d'avancement, on calcule une approximation "front" :
  // - si SUSPENDU => risque élevé
  // - sinon risque calculé avec heuristique (dates + budget). C'est une base M2, en attendant une vraie API risk.
  private applyRisques(all: ProjetResponse[]): void {
    const today = new Date();

    const parseDate = (s: string | null): Date | null => {
      if (!s) return null;
      const d = new Date(s);
      return Number.isNaN(d.getTime()) ? null : d;
    };

    // heuristique avancement approximatif: basé sur progression temporelle (si dates présentes)
    const approxAvancement = (p: ProjetResponse): number | null => {
      const start = parseDate(p.dateDebutPrevue);
      const end = parseDate(p.dateFinPrevue);
      if (!start || !end) return null;

      const total = end.getTime() - start.getTime();
      if (total <= 0) return null;

      const done = today.getTime() - start.getTime();
      const ratio = done / total;
      const pct = Math.max(0, Math.min(100, ratio * 100));
      return pct;
    };

    const riskScore = (p: ProjetResponse): number => {
      let s = 0;

      // statut
      if (p.statut === 'SUSPENDU') s += 60;
      if (p.statut === 'ABANDONNE') s += 90;

      // avancement (approx)
      const a = approxAvancement(p);
      if (a === null) s += 20; // pas assez de data
      else if (a < 5) s += 70;
      else if (a < 10) s += 55;
      else if (a < 15) s += 40;
      else if (a < 25) s += 20;

      // impact budget
      const b = Number(p.budgetInitial ?? 0);
      if (b >= 1_000_000_000) s += 10;
      if (b >= 10_000_000_000) s += 10;

      return Math.min(100, s);
    };

    const label = (s: number): string => {
      if (s >= 80) return `CRITIQUE (${s}/100)`;
      if (s >= 60) return `ÉLEVÉ (${s}/100)`;
      if (s >= 35) return `MOYEN (${s}/100)`;
      return `FAIBLE (${s}/100)`;
    };

    // “< 15%” : on prend l'approxAvancement quand possible; sinon on considère SUSPENDU/ABANDONNE comme à risque
    const risky = (all ?? [])
      .map((p) => {
        const av = approxAvancement(p); // peut être null
        const isLow = av !== null ? av < 15 : (p.statut === 'SUSPENDU' || p.statut === 'ABANDONNE');
        return { p, av, s: riskScore(p), isLow };
      })
      .filter((x) => x.isLow)
      .sort((a, b) => b.s - a.s)
      .slice(0, 10);

    this.loadingRisques = false;

    if (risky.length === 0) {
      this.emptyRisques = true;
      this.riskRows = [];
      return;
    }

    this.emptyRisques = false;
    this.riskRows = risky.map(({ p, av, s }) => ({
      code: `PIP-${String(p.id).padStart(3, '0')}`,
      intitule: p.intitule ?? '—',
      region: p.regionNom ?? '—',
      statut: p.statut,
      avancement: av === null ? '—' : `${Math.round(av)}%`,
      risque: label(s),
      go: '↗',
    }));
  }

  // ✅ M2: Data Quality / Audit SI
  private applyDataQuality(all: ProjetResponse[]): void {
    const total = all.length;

    const missingRegion = all.filter((p) => !p.regionId).length;
    const missingCoords = all.filter((p) => p.latitude == null || p.longitude == null).length;
    const missingBudget = all.filter((p) => p.budgetInitial == null).length;
    const missingDates = all.filter((p) => !p.dateDebutPrevue || !p.dateFinPrevue).length;

    const pct = (n: number) => (total === 0 ? '0%' : `${Math.round((n / total) * 100)}%`);

    this.qualityRows = [
      {
        indicateur: 'Projets sans région',
        valeur: `${missingRegion} / ${total} (${pct(missingRegion)})`,
        action: 'Compléter regionId (référentiel) pour activer les filtres SIG et analytics.',
      },
      {
        indicateur: 'Projets sans coordonnées GPS',
        valeur: `${missingCoords} / ${total} (${pct(missingCoords)})`,
        action: 'Saisir latitude/longitude pour affichage carte + contrôle terrain.',
      },
      {
        indicateur: 'Projets sans budget initial',
        valeur: `${missingBudget} / ${total} (${pct(missingBudget)})`,
        action: 'Renseigner budgetInitial pour KPI financiers et classements.',
      },
      {
        indicateur: 'Projets sans dates prévues',
        valeur: `${missingDates} / ${total} (${pct(missingDates)})`,
        action: 'Renseigner dateDebutPrevue/dateFinPrevue pour estimation avancement/retard.',
      },
    ];

    this.loadingQuality = false;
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

  private extractError(e: any): string {
    return String(e?.error?.message || e?.error?.error || 'Erreur dashboard API');
  }
}