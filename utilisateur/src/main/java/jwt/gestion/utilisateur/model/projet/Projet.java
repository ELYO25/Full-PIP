package jwt.gestion.utilisateur.model.projet;

import jakarta.persistence.*;
import jwt.gestion.utilisateur.model.enums.StatutProjet;
import jwt.gestion.utilisateur.model.ref.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "projet", indexes = {
        @Index(name = "idx_projet_ministere", columnList = "ministere_id"),
        @Index(name = "idx_projet_region", columnList = "region_id"),
        @Index(name = "idx_projet_district", columnList = "district_id"),
        @Index(name = "idx_projet_commune", columnList = "commune_id")
})
@Getter
@Setter
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String intitule;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutProjet statut = StatutProjet.EN_COURS;

    // Budget (simple)
    @Column
    private Double budgetInitial;

    // Dates (prévision)
    private LocalDate dateDebutPrevue;
    private LocalDate dateFinPrevue;

    // Localisation (pour marker Leaflet)
    private Double latitude;
    private Double longitude;

    // Références
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ministere_id")
    private Ministere ministere;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "district_id")
    private District district;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commune_id")
    private Commune commune;
}