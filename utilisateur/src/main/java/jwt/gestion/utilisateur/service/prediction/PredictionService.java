package jwt.gestion.utilisateur.service.prediction;

import jwt.gestion.utilisateur.dto.prediction.PredictionResponse;
import jwt.gestion.utilisateur.model.enums.Trimestre;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.suivi.SuiviBudgetaire;
import jwt.gestion.utilisateur.model.suivi.SuiviTrimestriel;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.repository.SuiviBudgetaireRepository;
import jwt.gestion.utilisateur.repository.SuiviTrimestrielRepository;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PredictionService {

    private final ProjetRepository projetRepo;
    private final SuiviBudgetaireRepository budgetRepo;
    private final SuiviTrimestrielRepository trimesRepo;
    private final ScopeService scopeService;
    private final JournalMetierService journal;

    public PredictionService(ProjetRepository projetRepo,
                             SuiviBudgetaireRepository budgetRepo,
                             SuiviTrimestrielRepository trimesRepo,
                             ScopeService scopeService,
                             JournalMetierService journal) {
        this.projetRepo = projetRepo;
        this.budgetRepo = budgetRepo;
        this.trimesRepo = trimesRepo;
        this.scopeService = scopeService;
        this.journal = journal;
    }

    // ⚠️ Write transaction (journal.record écrit en DB)
    @Transactional(readOnly = false)
    public PredictionResponse predictOne(Long projetId) {
        Projet p = scopeService.loadProjetForRead(projetId);

        SuiviBudgetaire b = budgetRepo.findByProjetId(projetId).orElse(null);
        SuiviTrimestriel lastT = findLastTrimestrielRobust(projetId);

        PredictionResponse resp = compute(p, b, lastT);

        journal.record("PREDICTION", projetId, "PREDICT", "Prediction generer pour le projet=" + projetId);
        return resp;
    }

    // ⚠️ Write transaction (journal.record écrit en DB)
    @Transactional(readOnly = false)
    public List<PredictionResponse> predictAllVisible() {
        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepo.findAll());
        List<PredictionResponse> out = new ArrayList<>();

        for (Projet p : projets) {
            SuiviBudgetaire b = budgetRepo.findByProjetId(p.getId()).orElse(null);
            SuiviTrimestriel lastT = findLastTrimestrielRobust(p.getId());
            out.add(compute(p, b, lastT));
        }

        journal.record("PREDICTION", null, "PREDICT_ALL", "Prediction generated pour visibilite des nombres des projets=" + out.size());
        return out;
    }

    // robuste: dernier = max(annee, trimestre, updatedAt)
    private SuiviTrimestriel findLastTrimestrielRobust(Long projetId) {
        List<SuiviTrimestriel> list = trimesRepo.findByProjetIdOrderByAnneeDescTrimestreAsc(projetId);
        if (list == null || list.isEmpty()) return null;

        return list.stream().max(Comparator
                .comparing(SuiviTrimestriel::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(s -> trimestreRank(s.getTrimestre()), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(SuiviTrimestriel::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
        ).orElse(null);
    }

    private Integer trimestreRank(Trimestre t) {
        if (t == null) return null;
        return switch (t) {
            case T1 -> 1;
            case T2 -> 2;
            case T3 -> 3;
            case T4 -> 4;
        };
    }

    private PredictionResponse compute(Projet p, SuiviBudgetaire b, SuiviTrimestriel lastT) {

        // ---- budgets ----
        double initial = (b != null ? nz(b.getBudgetInitial()) : 0.0);
        if (initial <= 0) initial = nz(p.getBudgetInitial()); // fallback projet

        double engage = (b != null ? nz(b.getBudgetEngage()) : 0.0);
        double paye   = (b != null ? nz(b.getBudgetPaye()) : 0.0);

        // ---- avancement ----
        Integer avancement = null;
        if (lastT != null && lastT.getTauxAvancement() != null) {
            avancement = clampInt(lastT.getTauxAvancement(), 0, 100);
        }

        // ---- Risque budget (0..100) ----
        int riskBudget;
        if (initial > 0) {
            double ratioEngage = engage / initial;

            if (ratioEngage >= 1.0) riskBudget = 95;
            else if (ratioEngage >= 0.9) riskBudget = 80;
            else if (ratioEngage >= 0.75) riskBudget = 55;
            else if (ratioEngage >= 0.5) riskBudget = 35;
            else riskBudget = 15;

        } else {
            riskBudget = 50;
        }

        if (engage > 0 && avancement != null) {
            double ratioPaye = paye / engage;
            if (ratioPaye >= 0.9 && avancement < 50) {
                riskBudget = Math.min(100, riskBudget + 20);
            }
        }

        // ---- Risque retard (0..100) ----
        int riskDelay;
        LocalDate start = p.getDateDebutPrevue();
        LocalDate end = p.getDateFinPrevue();

        if (start != null && end != null && avancement != null) {

            long totalDays = ChronoUnit.DAYS.between(start, end);
            if (totalDays <= 0) {
                riskDelay = 60;
            } else {
                long elapsed = ChronoUnit.DAYS.between(start, LocalDate.now());

                if (elapsed <= 0) {
                    riskDelay = 25;
                } else {
                    double expectedProgress = (elapsed * 100.0) / totalDays;
                    double gap = expectedProgress - avancement;

                    if (gap >= 40) riskDelay = 90;
                    else if (gap >= 25) riskDelay = 75;
                    else if (gap >= 15) riskDelay = 60;
                    else if (gap >= 5) riskDelay = 40;
                    else riskDelay = 20;
                }
            }
        } else {
            riskDelay = 40;
        }

        // ---- Date fin estimée ----
        LocalDate estimatedEnd = null;
        if (start != null && avancement != null && avancement > 0) {
            long elapsed = ChronoUnit.DAYS.between(start, LocalDate.now());
            if (elapsed > 0) {
                double ratePerDay = avancement / (double) elapsed;
                if (ratePerDay > 0) {
                    long remainingDays = Math.round((100.0 - avancement) / ratePerDay);
                    estimatedEnd = LocalDate.now().plusDays(Math.max(0, remainingDays));
                }
            }
        }

        // ---- Recommandations ----
        List<String> reco = new ArrayList<>();
        if (riskBudget >= 80) reco.add("Renforcer le contrôle budgétaire (engagements/avenants) et justification des écarts.");
        if (riskDelay >= 75) reco.add("Plan d’accélération: replanification + suivi terrain hebdomadaire + actions correctives.");
        if (avancement != null && avancement < 30) reco.add("Prioriser la levée des blocages opérationnels (appro, prestataire, autorisations).");
        if (estimatedEnd != null && end != null && estimatedEnd.isAfter(end)) reco.add("Risque de dépassement du délai prévu : mettre à jour le planning et valider le nouveau jalonnement.");
        if (reco.isEmpty()) reco.add("Situation stable : maintenir le rythme de reporting trimestriel et la traçabilité.");

        return PredictionResponse.builder()
                .projetId(p.getId())
                .intitule(p.getIntitule())
                .risqueDepassementBudget(clampInt(riskBudget, 0, 100))
                .risqueRetard(clampInt(riskDelay, 0, 100))
                .dateFinEstimee(estimatedEnd)
                .recommandations(reco)
                .budgetInitial(initial)
                .budgetEngage(engage)
                .budgetPaye(paye)
                .tauxAvancement(avancement)
                .build();
    }

    private double nz(Double v) { return v == null ? 0.0 : v; }

    private int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}