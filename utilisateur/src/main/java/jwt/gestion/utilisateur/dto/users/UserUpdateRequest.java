package jwt.gestion.utilisateur.dto.users;

import jakarta.validation.constraints.NotNull;
import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserUpdateRequest {

    @NotNull(message = "role is required")
    private RoleName role;

    private String nomComplet;
    private String email;
    private Long ministereId;
    private Boolean enabled;
}