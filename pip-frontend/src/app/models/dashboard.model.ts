export type DashboardKpiResponse = {
  // Projets
  totalProjets: number;
  projetsEnCours: number;
  projetsAcheves: number;
  projetsSuspendus: number;
  projetsAbandonnes: number;

  // Budgets
  budgetInitialTotal: number;
  budgetEngageTotal: number;
  budgetPayeTotal: number;

  // Avancement
  avancementMoyen: number;

  // Qualité suivi
  suivisTrimestrielsTotal: number;
  suivisValidesTotal: number;
};

export type DashboardStatutCountResponse = {
  statut: string; // EN_COURS, ACHEVE...
  count: number;
};

export type DashboardRegionKpiResponse = {
  regionId: number;
  regionNom: string;
  totalProjets: number;
  budgetInitialTotal: number;
  avancementMoyen: number;
};

export type DashboardMinistereKpiResponse = {
  ministereId: number;
  ministereNom: string;
  totalProjets: number;
  budgetInitialTotal: number;
  budgetEngageTotal: number;
  budgetPayeTotal: number;
  avancementMoyen: number;
};