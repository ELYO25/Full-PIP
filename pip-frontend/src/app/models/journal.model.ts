export interface JournalMetier {
  id?: number;

  // Identité de l’acteur (souvent dérivé du JWT côté backend)
  actorUsername?: string | null;
  actorRole?: string | null;

  // Ce que ton code appelle "type" dans journal.record("PREDICTION", ...)
  type?: string; // ex: "PREDICTION", "PROJET", "BUDGET", etc.

  // Entité liée
  entityType?: string | null; // parfois le même que type
  entityId?: number | null;

  action?: string | null; // ex: "PREDICT", "CREATE", "UPDATE"
  message?: string | null;

  createdAt?: string; // Instant ISO
}