package jwt.gestion.utilisateur.controller;

import jakarta.validation.Valid;
import jwt.gestion.utilisateur.dto.suivi.SuiviBudgetaireRequest;
import jwt.gestion.utilisateur.dto.suivi.SuiviBudgetaireResponse;
import jwt.gestion.utilisateur.service.suivi.SuiviBudgetaireService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/budgets")
public class SuiviBudgetaireController {

    private final SuiviBudgetaireService service;

    public SuiviBudgetaireController(SuiviBudgetaireService service) {
        this.service = service;
    }

    // GET /api/budgets/projets/{projetId}
    @GetMapping("/projets/{projetId}")
    public ResponseEntity<SuiviBudgetaireResponse> get(@PathVariable Long projetId) {
        return ResponseEntity.ok(service.getByProjet(projetId));
    }

    // PUT (UPSERT) /api/budgets/projets/{projetId}
    @PutMapping("/projets/{projetId}")
    public ResponseEntity<SuiviBudgetaireResponse> upsert(
            @PathVariable Long projetId,
            @Valid @RequestBody SuiviBudgetaireRequest req
    ) {
        return ResponseEntity.ok(service.upsert(projetId, req));
    }

    // DELETE /api/budgets/projets/{projetId}
    @DeleteMapping("/projets/{projetId}")
    public ResponseEntity<Void> delete(@PathVariable Long projetId) {
        service.deleteByProjet(projetId);
        return ResponseEntity.noContent().build();
    }
}