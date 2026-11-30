package jwt.gestion.utilisateur.dto.projet;

import jwt.gestion.utilisateur.model.enums.StatutProjet;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class ProjetResponse {
    private Long id;
    private String intitule;
    private String description;
    private StatutProjet statut;
    private Double budgetInitial;
    private LocalDate dateDebutPrevue;
    private LocalDate dateFinPrevue;
    private Double latitude;
    private Double longitude;

    private Long ministereId;
    private String ministereNom;

    private Long regionId;
    private String regionNom;

    private Long districtId;
    private String districtNom;

    private Long communeId;
    private String communeNom;
}