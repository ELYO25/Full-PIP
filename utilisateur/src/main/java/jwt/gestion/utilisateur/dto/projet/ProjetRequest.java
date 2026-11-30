package jwt.gestion.utilisateur.dto.projet;

import jakarta.validation.constraints.NotBlank;
import jwt.gestion.utilisateur.model.enums.StatutProjet;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ProjetRequest {

    @NotBlank(message = "intitule is required")
    private String intitule;

    private String description;
    private StatutProjet statut;
    private Double budgetInitial;
    private LocalDate dateDebutPrevue;
    private LocalDate dateFinPrevue;
    private Double latitude;
    private Double longitude;

    private Long ministereId;
    private Long regionId;
    private Long districtId;
    private Long communeId;
}