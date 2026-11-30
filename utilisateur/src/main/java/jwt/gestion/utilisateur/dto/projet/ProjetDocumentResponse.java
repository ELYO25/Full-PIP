package jwt.gestion.utilisateur.dto.projet;

import jwt.gestion.utilisateur.model.enums.DocumentType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ProjetDocumentResponse {
    private Long id;
    private Long projetId;
    private DocumentType type;
    private String commentaire;

    private String originalName;
    private String contentType;
    private long size;
    private Instant uploadedAt;

    private String downloadUrl; // pratique côté front
}