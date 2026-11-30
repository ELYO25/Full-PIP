package jwt.gestion.utilisateur.service.auth;

import jwt.gestion.utilisateur.dto.auth.LoginRequest;
import jwt.gestion.utilisateur.dto.auth.LoginResponse;
import jwt.gestion.utilisateur.dto.auth.MeResponse;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.UnauthorizedException;
import jwt.gestion.utilisateur.model.auth.Utilisateur;
import jwt.gestion.utilisateur.repository.UtilisateurRepository;
import jwt.gestion.utilisateur.security.JwtService;
import jwt.gestion.utilisateur.security.SecurityUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UtilisateurRepository utilisateurRepository;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager,
                       UtilisateurRepository utilisateurRepository,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.utilisateurRepository = utilisateurRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
        );

        // Si authenticate passe, le user existe et le password est OK
        Utilisateur u = utilisateurRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        Map<String, Object> claims = new HashMap<>();
        claims.put("role", u.getRole().name());

        String access = jwtService.generateAccessToken(u.getUsername(), claims);
        String refresh = jwtService.generateRefreshToken(u.getUsername(), claims);

        return LoginResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .role(u.getRole())
                .username(u.getUsername())
                .build();
    }

    public LoginResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BadRequestException("refreshToken is required");
        }

        if (!jwtService.isTokenValid(refreshToken)) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        String username = jwtService.extractUsername(refreshToken);
        Utilisateur u = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        Map<String, Object> claims = new HashMap<>();
        claims.put("role", u.getRole().name());

        String access = jwtService.generateAccessToken(u.getUsername(), claims);
        String refresh = jwtService.generateRefreshToken(u.getUsername(), claims);

        return LoginResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .role(u.getRole())
                .username(u.getUsername())
                .build();
    }

    public MeResponse me() {
        String username = SecurityUtils.currentUsername();
        if (username == null) throw new UnauthorizedException("Unauthorized");

        Utilisateur u = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        return MeResponse.builder()
                .username(u.getUsername())
                .role(u.getRole())
                .build();
    }
}