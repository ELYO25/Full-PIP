package jwt.gestion.utilisateur.dto.dashboard;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardKpiResponse {

    // Projets
    private long totalProjets;
    private long projetsEnCours;
    private long projetsAcheves;
    private long projetsSuspendus;
    private long projetsAbandonnes;

    // Budget (somme sur suivi_budgetaire)
    private double budgetInitialTotal;
    private double budgetEngageTotal;
    private double budgetPayeTotal;

    // Avancement (moyenne du dernier suivi trimestriel par projet)
    private double avancementMoyen; // 0..100

    // Qualité suivi
    private long suivisTrimestrielsTotal;
    private long suivisValidesTotal;
}