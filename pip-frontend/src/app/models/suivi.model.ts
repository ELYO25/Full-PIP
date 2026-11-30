export type Trimestre = 'T1' | 'T2' | 'T3' | 'T4';

export type SuiviBudgetaireRequest = {
  budgetInitial: number;
  budgetEngage: number;
  budgetPaye: number;
  commentaire?: string | null;
};

export type SuiviBudgetaireResponse = {
  id: number;
  projetId: number;

  budgetInitial: number;
  budgetEngage: number;
  budgetPaye: number;

  budgetRestant: number;
  commentaire?: string | null;
  updatedAt?: string;
};

export type SuiviTrimestrielRequest = {
  annee: number;
  trimestre: Trimestre;
  tauxAvancement: number; // 0..100
  commentaire?: string | null;
};

export type PhotoTerrainResponse = {
  id: number;
  suiviId: number;
  commentaire?: string | null;

  originalName: string;
  contentType?: string | null;
  size: number;
  uploadedAt?: string;

  downloadUrl: string;
};

export type SuiviTrimestrielResponse = {
  id: number;
  projetId: number;

  annee: number;
  trimestre: Trimestre;

  tauxAvancement: number;
  commentaire?: string | null;

  valide: boolean;
  commentaireValidation?: string | null;

  createdAt?: string;
  updatedAt?: string;

  photos?: PhotoTerrainResponse[];
};

export type ValidationRequest = {
  valide: boolean;
  commentaireValidation?: string | null;
};