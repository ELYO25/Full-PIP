package jwt.gestion.utilisateur.model.suivi;

import jakarta.persistence.*;
import jwt.gestion.utilisateur.model.projet.Projet;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "suivi_budgetaire", indexes = {
        @Index(name = "idx_suivi_budgetaire_projet", columnList = "projet_id", unique = true)
})
@Getter
@Setter
public class SuiviBudgetaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 1–1 avec Projet
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "projet_id", nullable = false, unique = true)
    private Projet projet;

    // Montants (Ariary ou autre, tu peux rester Double pour l’instant)
    @Column(nullable = false)
    private Double budgetInitial = 0.0;

    @Column(nullable = false)
    private Double budgetEngage = 0.0;

    @Column(nullable = false)
    private Double budgetPaye = 0.0;

    @Column(length = 2000)
    private String commentaire;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();
}