package jwt.gestion.utilisateur.model.auth;

import jakarta.persistence.*;
import jwt.gestion.utilisateur.model.enums.RoleName;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "utilisateur", indexes = {
        @Index(name = "idx_utilisateur_username", columnList = "username", unique = true),
        @Index(name = "idx_utilisateur_role", columnList = "role"),
        @Index(name = "idx_utilisateur_ministere", columnList = "ministereId")
})
@Getter
@Setter
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleName role;

    @Column(nullable = false)
    private boolean enabled = true;

    // --- infos profil (optionnel) ---
    @Column(length = 150)
    private String nomComplet;

    @Column(length = 150)
    private String email;

    // --- périmètre données (scoping) plus tard ---
    // pour MINISTERE : limite l'accès aux données du ministère
    @Column
    private Long ministereId;
}