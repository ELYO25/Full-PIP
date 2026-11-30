package jwt.gestion.utilisateur.model.suivi;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "photo_terrain", indexes = {
        @Index(name = "idx_photo_suivi", columnList = "suivi_id")
})
@Getter
@Setter
public class PhotoTerrain {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // n–1 vers SuiviTrimestriel
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "suivi_id", nullable = false)
    private SuiviTrimestriel suivi;

    @Column(length = 1000)
    private String commentaire;

    // Métadonnées fichier
    @Column(nullable = false, length = 255)
    private String originalName;

    @Column(nullable = false, length = 255)
    private String storedName;

    @Column(length = 120)
    private String contentType;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false, length = 600)
    private String storagePath;

    @Column(nullable = false)
    private Instant uploadedAt = Instant.now();
}