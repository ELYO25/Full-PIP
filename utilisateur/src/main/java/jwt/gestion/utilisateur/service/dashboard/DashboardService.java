package jwt.gestion.utilisateur.service.dashboard;

import jwt.gestion.utilisateur.dto.dashboard.DashboardKpiResponse;
import jwt.gestion.utilisateur.dto.dashboard.DashboardRegionKpiResponse;
import jwt.gestion.utilisateur.dto.dashboard.DashboardStatutCountResponse;
import jwt.gestion.utilisateur.model.enums.StatutProjet;
import jwt.gestion.utilisateur.model.enums.Trimestre;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.ref.Region;
import jwt.gestion.utilisateur.model.suivi.SuiviBudgetaire;
import jwt.gestion.utilisateur.model.suivi.SuiviTrimestriel;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.repository.SuiviBudgetaireRepository;
import jwt.gestion.utilisateur.repository.SuiviTrimestrielRepository;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jwt.gestion.utilisateur.dto.dashboard.DashboardMinistereKpiResponse;
import jwt.gestion.utilisateur.model.ref.Ministere;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ProjetRepository projetRepository;
    private final SuiviBudgetaireRepository budgetRepository;
    private final SuiviTrimestrielRepository suiviTrimestrielRepository;
    private final ScopeService scopeService;

    public DashboardService(ProjetRepository projetRepository,
                            SuiviBudgetaireRepository budgetRepository,
                            SuiviTrimestrielRepository suiviTrimestrielRepository,
                            ScopeService scopeService) {
        this.projetRepository = projetRepository;
        this.budgetRepository = budgetRepository;
        this.suiviTrimestrielRepository = suiviTrimestrielRepository;
        this.scopeService = scopeService;
    }

    // -------------------------
    // KPI global
    // -------------------------
    public DashboardKpiResponse kpis() {

        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepository.findAll());
        long total = projets.size();

        long enCours = projets.stream().filter(p -> p.getStatut() == StatutProjet.EN_COURS).count();
        long acheves = projets.stream().filter(p -> p.getStatut() == StatutProjet.ACHEVE).count();
        long suspendus = projets.stream().filter(p -> p.getStatut() == StatutProjet.SUSPENDU).count();
        long abandonnes = projets.stream().filter(p -> p.getStatut() == StatutProjet.ABANDONNE).count();

        List<Long> projetIds = projets.stream().map(Projet::getId).filter(Objects::nonNull).toList();

        Map<Long, SuiviBudgetaire> byProjetBudget = budgetRepository.findByProjetIdIn(projetIds).stream()
                .collect(Collectors.toMap(b -> b.getProjet().getId(), b -> b));

        double budgetInitialTotal = 0.0;
        double budgetEngageTotal = 0.0;
        double budgetPayeTotal = 0.0;

        for (Projet p : projets) {
            SuiviBudgetaire b = byProjetBudget.get(p.getId());
            double bi = (b != null ? nz(b.getBudgetInitial()) : nz(p.getBudgetInitial()));
            double be = (b != null ? nz(b.getBudgetEngage()) : 0.0);
            double bp = (b != null ? nz(b.getBudgetPaye()) : 0.0);

            budgetInitialTotal += bi;
            budgetEngageTotal += be;
            budgetPayeTotal += bp;
        }

        List<SuiviTrimestriel> suivis = suiviTrimestrielRepository.findByProjetIdIn(projetIds);
        long suivisTotal = suivis.size();
        long suivisValides = suivis.stream().filter(SuiviTrimestriel::isValide).count();

        double avancementMoyen = computeLatestProgressAverage(suivis);

        return DashboardKpiResponse.builder()
                .totalProjets(total)
                .projetsEnCours(enCours)
                .projetsAcheves(acheves)
                .projetsSuspendus(suspendus)
                .projetsAbandonnes(abandonnes)
                .budgetInitialTotal(budgetInitialTotal)
                .budgetEngageTotal(budgetEngageTotal)
                .budgetPayeTotal(budgetPayeTotal)
                .avancementMoyen(avancementMoyen)
                .suivisTrimestrielsTotal(suivisTotal)
                .suivisValidesTotal(suivisValides)
                .build();
    }

    
 // -------------------------
 // KPI par ministère (ADMIN)
 // -------------------------
 public List<DashboardMinistereKpiResponse> byMinistereTop(int limit) {
     if (limit <= 0) limit = 10;
     if (limit > 50) limit = 50;

     // ADMIN only: on agrège sur tout
     List<Projet> projets = projetRepository.findAll();

     List<Long> projetIds = projets.stream()
             .map(Projet::getId)
             .filter(Objects::nonNull)
             .toList();

     Map<Long, SuiviBudgetaire> byProjetBudget = budgetRepository.findByProjetIdIn(projetIds).stream()
             .collect(Collectors.toMap(b -> b.getProjet().getId(), b -> b));

     List<SuiviTrimestriel> suivis = suiviTrimestrielRepository.findByProjetIdIn(projetIds);
     Map<Long, Integer> latestProgressByProjet = latestProgressByProjet(suivis); // déjà dans ton service

     // group par ministereId
     Map<Long, List<Projet>> byMinistere = projets.stream()
             .collect(Collectors.groupingBy(p -> p.getMinistere() != null ? p.getMinistere().getId() : -1L));

     List<DashboardMinistereKpiResponse> out = new ArrayList<>();

     for (Map.Entry<Long, List<Projet>> e : byMinistere.entrySet()) {
         Long ministereId = e.getKey();
         List<Projet> ps = e.getValue();

         String ministereNom;
         if (ministereId != -1L) {
             Ministere m = ps.get(0).getMinistere();
             ministereNom = (m != null ? m.getNom() : null);
         } else {
             ministereNom = "NON_RENSEIGNE";
         }

         double biTotal = 0.0;
         double beTotal = 0.0;
         double bpTotal = 0.0;

         double avSum = 0.0;
         long avCount = 0;

         for (Projet p : ps) {
             SuiviBudgetaire b = byProjetBudget.get(p.getId());

             double bi = (b != null ? nz(b.getBudgetInitial()) : nz(p.getBudgetInitial()));
             double be = (b != null ? nz(b.getBudgetEngage()) : 0.0);
             double bp = (b != null ? nz(b.getBudgetPaye()) : 0.0);

             biTotal += bi;
             beTotal += be;
             bpTotal += bp;

             Integer av = latestProgressByProjet.get(p.getId());
             if (av != null) {
                 avSum += clamp(av, 0, 100);
                 avCount++;
             }
         }

         double avMoyen = avCount == 0 ? 0.0 : (avSum / avCount);

         out.add(DashboardMinistereKpiResponse.builder()
                 .ministereId(ministereId == -1L ? null : ministereId)
                 .ministereNom(ministereNom)
                 .totalProjets(ps.size())
                 .budgetInitialTotal(biTotal)
                 .budgetEngageTotal(beTotal)
                 .budgetPayeTotal(bpTotal)
                 .avancementMoyen(avMoyen)
                 .build());
     }

     // tri: plus de projets, puis budget initial
     out.sort(Comparator
             .comparing(DashboardMinistereKpiResponse::getTotalProjets).reversed()
             .thenComparing(DashboardMinistereKpiResponse::getBudgetInitialTotal).reversed()
     );

     return out.stream().limit(limit).toList();
 }
    
    // -------------------------
    // Répartition par statut
    // -------------------------
    public List<DashboardStatutCountResponse> byStatut() {
        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepository.findAll());

        Map<StatutProjet, Long> counts = projets.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getStatut() == null ? StatutProjet.EN_COURS : p.getStatut(),
                        Collectors.counting()
                ));

        // ordre stable
        List<StatutProjet> order = List.of(
                StatutProjet.EN_COURS,
                StatutProjet.ACHEVE,
                StatutProjet.SUSPENDU,
                StatutProjet.ABANDONNE
        );

        List<DashboardStatutCountResponse> out = new ArrayList<>();
        for (StatutProjet st : order) {
            out.add(DashboardStatutCountResponse.builder()
                    .statut(st.name())
                    .count(counts.getOrDefault(st, 0L))
                    .build());
        }
        return out;
    }

    // -------------------------
    // KPI par région (Top N)
    // -------------------------
    public List<DashboardRegionKpiResponse> byRegionTop(int limit) {
        if (limit <= 0) limit = 10;
        if (limit > 50) limit = 50;

        List<Projet> projets = scopeService.filterProjetsForCurrentUser(projetRepository.findAll());
        List<Long> projetIds = projets.stream().map(Projet::getId).filter(Objects::nonNull).toList();

        Map<Long, SuiviBudgetaire> byProjetBudget = budgetRepository.findByProjetIdIn(projetIds).stream()
                .collect(Collectors.toMap(b -> b.getProjet().getId(), b -> b));

        List<SuiviTrimestriel> suivis = suiviTrimestrielRepository.findByProjetIdIn(projetIds);
        Map<Long, Integer> latestProgressByProjet = latestProgressByProjet(suivis);

        // group par regionId
        Map<Long, List<Projet>> byRegion = projets.stream()
                .collect(Collectors.groupingBy(p -> p.getRegion() != null ? p.getRegion().getId() : -1L));

        List<DashboardRegionKpiResponse> out = new ArrayList<>();

        for (Map.Entry<Long, List<Projet>> e : byRegion.entrySet()) {
            Long regionId = e.getKey();
            List<Projet> ps = e.getValue();

            String regionNom = null;
            if (regionId != -1L) {
                Region r = ps.get(0).getRegion();
                regionNom = (r != null ? r.getNom() : null);
            } else {
                regionNom = "NON_RENSEIGNEE";
            }

            double budgetInitialTotal = 0.0;
            double avSum = 0.0;
            long avCount = 0;

            for (Projet p : ps) {
                SuiviBudgetaire b = byProjetBudget.get(p.getId());
                double bi = (b != null ? nz(b.getBudgetInitial()) : nz(p.getBudgetInitial()));
                budgetInitialTotal += bi;

                Integer av = latestProgressByProjet.get(p.getId());
                if (av != null) {
                    avSum += clamp(av, 0, 100);
                    avCount++;
                }
            }

            double avMoyen = avCount == 0 ? 0.0 : (avSum / avCount);

            out.add(DashboardRegionKpiResponse.builder()
                    .regionId(regionId == -1L ? null : regionId)
                    .regionNom(regionNom)
                    .totalProjets(ps.size())
                    .budgetInitialTotal(budgetInitialTotal)
                    .avancementMoyen(avMoyen)
                    .build());
        }

        // tri: plus de projets d'abord, puis budget
        out.sort(Comparator
                .comparing(DashboardRegionKpiResponse::getTotalProjets).reversed()
                .thenComparing(DashboardRegionKpiResponse::getBudgetInitialTotal).reversed()
        );

        return out.stream().limit(limit).toList();
    }

    // -------------------------
    // Helpers (dernier suivi par projet)
    // -------------------------
    private double computeLatestProgressAverage(List<SuiviTrimestriel> suivis) {
        Map<Long, Integer> latest = latestProgressByProjet(suivis);
        if (latest.isEmpty()) return 0.0;
        double sum = latest.values().stream().mapToInt(v -> clamp(v, 0, 100)).sum();
        return sum / latest.size();
    }

    private Map<Long, Integer> latestProgressByProjet(List<SuiviTrimestriel> suivis) {
        Map<Long, SuiviTrimestriel> latest = new HashMap<>();
        if (suivis == null) return Map.of();

        for (SuiviTrimestriel s : suivis) {
            if (s.getProjet() == null || s.getProjet().getId() == null) continue;
            Long pid = s.getProjet().getId();

            SuiviTrimestriel cur = latest.get(pid);
            if (cur == null || compareSuivi(s, cur) > 0) latest.put(pid, s);
        }

        Map<Long, Integer> out = new HashMap<>();
        for (Map.Entry<Long, SuiviTrimestriel> e : latest.entrySet()) {
            Integer av = e.getValue().getTauxAvancement();
            out.put(e.getKey(), av == null ? 0 : av);
        }
        return out;
    }

    private int compareSuivi(SuiviTrimestriel a, SuiviTrimestriel b) {
        int c1 = Integer.compare(nzi(a.getAnnee()), nzi(b.getAnnee()));
        if (c1 != 0) return c1;

        int c2 = Integer.compare(trimestreRank(a.getTrimestre()), trimestreRank(b.getTrimestre()));
        if (c2 != 0) return c2;

        if (a.getUpdatedAt() == null && b.getUpdatedAt() == null) return 0;
        if (a.getUpdatedAt() == null) return -1;
        if (b.getUpdatedAt() == null) return 1;
        return a.getUpdatedAt().compareTo(b.getUpdatedAt());
    }

    private int trimestreRank(Trimestre t) {
        if (t == null) return 0;
        return switch (t) {
            case T1 -> 1;
            case T2 -> 2;
            case T3 -> 3;
            case T4 -> 4;
        };
    }

    private double nz(Double v) { return v == null ? 0.0 : v; }
    private int nzi(Integer v) { return v == null ? 0 : v; }
    private int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
}