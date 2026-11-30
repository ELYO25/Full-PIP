package jwt.gestion.utilisateur.dto.suivi;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SuiviBudgetaireRequest {

    @NotNull(message = "budgetInitial is required")
    private Double budgetInitial;

    @NotNull(message = "budgetEngage is required")
    private Double budgetEngage;

    @NotNull(message = "budgetPaye is required")
    private Double budgetPaye;

    private String commentaire;
}