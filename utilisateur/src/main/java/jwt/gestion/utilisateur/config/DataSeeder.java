package jwt.gestion.utilisateur.config;

import jwt.gestion.utilisateur.model.auth.Utilisateur;
import jwt.gestion.utilisateur.model.enums.RoleName;
import jwt.gestion.utilisateur.repository.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedAdmin(UtilisateurRepository repo, PasswordEncoder encoder) {
        return args -> {
            String adminUsername = "admin";
            String adminPassword = "admin1234";

            if (!repo.existsByUsername(adminUsername)) {
                Utilisateur u = new Utilisateur();
                u.setUsername(adminUsername);
                u.setPassword(encoder.encode(adminPassword));
                u.setRole(RoleName.ADMIN);
                u.setEnabled(true);
                repo.save(u);

                System.out.println("✅ ADMIN créé: username=admin password=admin1234");
            }
        };
    }
}

// POST http://localhost:8080/api/auth/login
// {
// "username": "admin",
// "password": "admin1234"
// }

// GET http://localhost:8080/api/auth/me
// Authorization: Bearer <accessToken>