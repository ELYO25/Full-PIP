package jwt.gestion.utilisateur.dto.dashboard;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardStatutCountResponse {
    private String statut; // EN_COURS, ACHEVE, ...
    private long count;
}