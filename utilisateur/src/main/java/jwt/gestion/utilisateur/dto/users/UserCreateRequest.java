package jwt.gestion.utilisateur.dto.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserCreateRequest {

    @NotBlank(message = "username is required")
    private String username;

    @NotBlank(message = "password is required")
    private String password;

    @NotNull(message = "role is required")
    private RoleName role;

    private String nomComplet;
    private String email;

    // requis seulement si role = MINISTERE (on laisse optional, contrôlé dans service)
    private Long ministereId;

    private Boolean enabled; // default true
}