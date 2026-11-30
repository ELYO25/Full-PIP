// src/app/models/prediction.model.ts

export interface PredictionResponse {
  projetId: number;
  intitule: string;

  risqueDepassementBudget: number; // 0..100
  risqueRetard: number;            // 0..100

  dateFinEstimee: string | null;   // LocalDate => ISO yyyy-MM-dd
  recommandations: string[];

  budgetInitial: number | null;
  budgetEngage: number | null;
  budgetPaye: number | null;

  tauxAvancement: number | null;   // 0..100 (dernier suivi) si dispo
}