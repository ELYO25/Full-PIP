package jwt.gestion.utilisateur.dto.auth;

import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MeResponse {
    private String username;
    private RoleName role;
}