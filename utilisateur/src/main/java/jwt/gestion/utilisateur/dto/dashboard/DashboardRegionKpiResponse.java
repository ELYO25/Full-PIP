package jwt.gestion.utilisateur.dto.dashboard;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardRegionKpiResponse {
    private Long regionId;
    private String regionNom;

    private long totalProjets;
    private double budgetInitialTotal;   // somme fallback projet.budgetInitial si suivi absent
    private double avancementMoyen;      // dernier suivi par projet
}