package jwt.gestion.utilisateur.dto.auth;

import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private RoleName role;
    private String username;
}