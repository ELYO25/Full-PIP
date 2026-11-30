export type StatutProjet = 'EN_COURS' | 'SUSPENDU' | 'ABANDONNE' | 'ACHEVE';

export type ProjetResponse = {
  id: number;
  intitule: string;
  description: string | null;
  statut: StatutProjet;
  budgetInitial: number | null;
  dateDebutPrevue: string | null; // YYYY-MM-DD
  dateFinPrevue: string | null;   // YYYY-MM-DD
  latitude: number | null;
  longitude: number | null;

  ministereId: number | null;
  ministereNom: string | null;

  regionId: number | null;
  regionNom: string | null;

  districtId: number | null;
  districtNom: string | null;

  communeId: number | null;
  communeNom: string | null;
};

export type ProjetRequest = {
  intitule: string;
  description?: string | null;
  statut?: StatutProjet | null;
  budgetInitial?: number | null;
  dateDebutPrevue?: string | null; // YYYY-MM-DD
  dateFinPrevue?: string | null;   // YYYY-MM-DD
  latitude?: number | null;
  longitude?: number | null;

  ministereId?: number | null;
  regionId?: number | null;
  districtId?: number | null;
  communeId?: number | null;
};