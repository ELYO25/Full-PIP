package jwt.gestion.utilisateur.dto.suivi;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ValidationRequest {
    @NotNull(message = "valide is required")
    private Boolean valide;

    private String commentaireValidation;
}