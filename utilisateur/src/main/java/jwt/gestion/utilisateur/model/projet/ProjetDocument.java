package jwt.gestion.utilisateur.model.projet;

import jakarta.persistence.*;
import jwt.gestion.utilisateur.model.enums.DocumentType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "projet_document", indexes = {
        @Index(name = "idx_doc_projet", columnList = "projet_id"),
        @Index(name = "idx_doc_type", columnList = "type")
})
@Getter
@Setter
public class ProjetDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "projet_id", nullable = false)
    private Projet projet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentType type;

    @Column(length = 500)
    private String commentaire;

    // Métadonnées
    @Column(nullable = false, length = 255)
    private String originalName;

    @Column(nullable = false, length = 255)
    private String storedName;

    @Column(length = 120)
    private String contentType;

    @Column(nullable = false)
    private long size;

    // Chemin relatif dans uploads/
    @Column(nullable = false, length = 600)
    private String storagePath;

    @Column(nullable = false)
    private Instant uploadedAt = Instant.now();
}