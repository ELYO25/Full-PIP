package jwt.gestion.utilisateur.dto.users;

import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserResponse {
    private Long id;
    private String username;
    private RoleName role;
    private boolean enabled;

    private String nomComplet;
    private String email;
    private Long ministereId;
}