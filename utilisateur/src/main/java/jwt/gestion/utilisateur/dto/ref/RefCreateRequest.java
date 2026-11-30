package jwt.gestion.utilisateur.dto.ref;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefCreateRequest {
    @NotBlank(message = "code is required")
    private String code;

    @NotBlank(message = "nom is required")
    private String nom;

    // utilisé pour District/Commune
    private Long parentId;
}