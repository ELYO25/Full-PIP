package jwt.gestion.utilisateur.dto.dashboard;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardMinistereKpiResponse {

    private Long ministereId;
    private String ministereNom;

    private long totalProjets;

    private double budgetInitialTotal;  // fallback projet.budgetInitial si suivi absent
    private double budgetEngageTotal;
    private double budgetPayeTotal;

    private double avancementMoyen;     // dernier suivi par projet
}