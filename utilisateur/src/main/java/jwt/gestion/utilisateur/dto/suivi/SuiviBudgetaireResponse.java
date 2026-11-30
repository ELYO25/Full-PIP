package jwt.gestion.utilisateur.dto.suivi;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class SuiviBudgetaireResponse {
    private Long id;
    private Long projetId;

    private Double budgetInitial;
    private Double budgetEngage;
    private Double budgetPaye;

    private Double budgetRestant; // calculé
    private String commentaire;
    private Instant updatedAt;
}