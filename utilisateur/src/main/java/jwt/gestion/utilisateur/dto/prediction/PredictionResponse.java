package jwt.gestion.utilisateur.dto.prediction;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class PredictionResponse {
    private Long projetId;
    private String intitule;

    private Integer risqueDepassementBudget; // 0..100
    private Integer risqueRetard;            // 0..100

    private LocalDate dateFinEstimee;        // null si pas calculable
    private List<String> recommandations;

    private Double budgetInitial;
    private Double budgetEngage;
    private Double budgetPaye;
    private Integer tauxAvancement;          // dernier suivi trimestriel (0..100) si dispo
}