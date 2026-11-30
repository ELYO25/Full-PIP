package jwt.gestion.utilisateur.dto.suivi;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jwt.gestion.utilisateur.model.enums.Trimestre;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SuiviTrimestrielRequest {

    @NotNull(message = "annee is required")
    private Integer annee;

    @NotNull(message = "trimestre is required")
    private Trimestre trimestre;

    @NotNull(message = "tauxAvancement is required")
    @Min(value = 0, message = "tauxAvancement must be >= 0")
    @Max(value = 100, message = "tauxAvancement must be <= 100")
    private Integer tauxAvancement;

    private String commentaire;
}