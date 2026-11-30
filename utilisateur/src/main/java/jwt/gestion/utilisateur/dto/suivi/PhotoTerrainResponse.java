package jwt.gestion.utilisateur.dto.suivi;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class PhotoTerrainResponse {
    private Long id;
    private Long suiviId;

    private String commentaire;

    private String originalName;
    private String contentType;
    private long size;
    private Instant uploadedAt;

    private String downloadUrl;
}