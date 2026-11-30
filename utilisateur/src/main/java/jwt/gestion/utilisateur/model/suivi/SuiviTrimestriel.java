package jwt.gestion.utilisateur.model.suivi;

import jakarta.persistence.*;
import jwt.gestion.utilisateur.model.enums.Trimestre;
import jwt.gestion.utilisateur.model.projet.Projet;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "suivi_trimestriel",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_suivi_trim_projet_annee_trim", columnNames = {"projet_id", "annee", "trimestre"})
        },
        indexes = {
                @Index(name = "idx_suivi_trim_projet", columnList = "projet_id"),
                @Index(name = "idx_suivi_trim_annee", columnList = "annee"),
                @Index(name = "idx_suivi_trim_trimestre", columnList = "trimestre")
        }
)
@Getter
@Setter
public class SuiviTrimestriel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // n–1 vers Projet
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "projet_id", nullable = false)
    private Projet projet;

    @Column(nullable = false)
    private Integer annee; // ex: 2026

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Trimestre trimestre; // T1..T4

    // Avancement / contenu
    @Column(nullable = false)
    private Integer tauxAvancement = 0; // 0..100

    @Column(length = 4000)
    private String commentaire;

    // Validation (ex: superviseur technique / responsable)
    @Column(nullable = false)
    private boolean valide = false;

    @Column(length = 2000)
    private String commentaireValidation;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();
}