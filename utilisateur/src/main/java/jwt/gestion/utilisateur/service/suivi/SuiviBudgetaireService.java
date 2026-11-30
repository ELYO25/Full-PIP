package jwt.gestion.utilisateur.service.suivi;

import jwt.gestion.utilisateur.dto.suivi.SuiviBudgetaireRequest;
import jwt.gestion.utilisateur.dto.suivi.SuiviBudgetaireResponse;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.suivi.SuiviBudgetaire;
import jwt.gestion.utilisateur.repository.SuiviBudgetaireRepository;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class SuiviBudgetaireService {

    private final SuiviBudgetaireRepository repo;
    private final JournalMetierService journal;
    private final ScopeService scopeService;

    public SuiviBudgetaireService(SuiviBudgetaireRepository repo,
                                  JournalMetierService journal,
                                  ScopeService scopeService) {
        this.repo = repo;
        this.journal = journal;
        this.scopeService = scopeService;
    }

    @Transactional(readOnly = true)
    public SuiviBudgetaireResponse getByProjet(Long projetId) {
        // Scoping READ
        scopeService.loadProjetForRead(projetId);

        SuiviBudgetaire sb = repo.findByProjetId(projetId)
                .orElseThrow(() -> new NotFoundException("Suivi budgetaire not found for projet " + projetId));
        return toResponse(sb);
    }

    /**
     * UPSERT: si existe => update, sinon create.
     */
    public SuiviBudgetaireResponse upsert(Long projetId, SuiviBudgetaireRequest req) {
        // Scoping WRITE
        Projet projet = scopeService.loadProjetForWrite(projetId);

        SuiviBudgetaire sb = repo.findByProjetId(projetId).orElseGet(() -> {
            SuiviBudgetaire n = new SuiviBudgetaire();
            n.setProjet(projet);
            // pas de createdAt chez toi
            return n;
        });

        applyAndValidate(sb, req);
        repo.save(sb);

        journal.record("BUDGET", sb.getId(), "UPSERT", "Suivi budgétaire upsert projetId=" + projetId);

        return toResponse(sb);
    }

    public void deleteByProjet(Long projetId) {
        // Scoping WRITE
        scopeService.loadProjetForWrite(projetId);

        SuiviBudgetaire sb = repo.findByProjetId(projetId)
                .orElseThrow(() -> new NotFoundException("Suivi budgetaire not found for projet " + projetId));

        repo.delete(sb);

        journal.record("BUDGET", sb.getId(), "DELETE", "Suivi budgétaire supprimé projetId=" + projetId);
    }

    private void applyAndValidate(SuiviBudgetaire sb, SuiviBudgetaireRequest req) {
        double initial = safe(req.getBudgetInitial());
        double engage = safe(req.getBudgetEngage());
        double paye = safe(req.getBudgetPaye());

        if (initial < 0 || engage < 0 || paye < 0) {
            throw new BadRequestException("Budget values must be >= 0");
        }
        if (engage > initial) {
            throw new BadRequestException("budgetEngage cannot be greater than budgetInitial");
        }
        if (paye > engage) {
            throw new BadRequestException("budgetPaye cannot be greater than budgetEngage");
        }

        sb.setBudgetInitial(initial);
        sb.setBudgetEngage(engage);
        sb.setBudgetPaye(paye);
        if (req.getCommentaire() != null) sb.setCommentaire(req.getCommentaire());

        sb.setUpdatedAt(Instant.now());
    }

    private double safe(Double v) {
        return v == null ? 0.0 : v;
    }

    private SuiviBudgetaireResponse toResponse(SuiviBudgetaire sb) {
        double restant = sb.getBudgetInitial() - sb.getBudgetEngage();
        return SuiviBudgetaireResponse.builder()
                .id(sb.getId())
                .projetId(sb.getProjet().getId())
                .budgetInitial(sb.getBudgetInitial())
                .budgetEngage(sb.getBudgetEngage())
                .budgetPaye(sb.getBudgetPaye())
                .budgetRestant(restant)
                .commentaire(sb.getCommentaire())
                .updatedAt(sb.getUpdatedAt())
                .build();
    }
}