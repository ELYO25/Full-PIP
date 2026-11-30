package jwt.gestion.utilisateur.dto.suivi;

import jwt.gestion.utilisateur.model.enums.Trimestre;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class SuiviTrimestrielResponse {
    private Long id;
    private Long projetId;

    private Integer annee;
    private Trimestre trimestre;

    private Integer tauxAvancement;
    private String commentaire;

    private boolean valide;
    private String commentaireValidation;

    private Instant createdAt;
    private Instant updatedAt;

    private List<PhotoTerrainResponse> photos;
}