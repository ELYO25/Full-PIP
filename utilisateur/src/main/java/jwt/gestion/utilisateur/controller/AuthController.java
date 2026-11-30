package jwt.gestion.utilisateur.controller;

import jakarta.validation.Valid;
import jwt.gestion.utilisateur.dto.auth.LoginRequest;
import jwt.gestion.utilisateur.dto.auth.LoginResponse;
import jwt.gestion.utilisateur.dto.auth.MeResponse;
import jwt.gestion.utilisateur.dto.auth.RefreshRequest;
import jwt.gestion.utilisateur.service.auth.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req.getRefreshToken()));
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me() {
        return ResponseEntity.ok(authService.me());
    }
}