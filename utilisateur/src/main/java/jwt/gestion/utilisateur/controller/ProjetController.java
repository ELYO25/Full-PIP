package jwt.gestion.utilisateur.controller;

import jakarta.validation.Valid;
import jwt.gestion.utilisateur.dto.projet.ProjetRequest;
import jwt.gestion.utilisateur.dto.projet.ProjetResponse;
import jwt.gestion.utilisateur.service.projet.ProjetService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projets")
public class ProjetController {

    private final ProjetService service;

    public ProjetController(ProjetService service) {
        this.service = service;
    }

    // GET /api/projets?ministereId=&regionId=&districtId=&communeId=
    @GetMapping
    public ResponseEntity<List<ProjetResponse>> list(
            @RequestParam(required = false) Long ministereId,
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) Long districtId,
            @RequestParam(required = false) Long communeId
    ) {
        return ResponseEntity.ok(service.list(ministereId, regionId, districtId, communeId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjetResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.get(id));
    }

    @PostMapping
    public ResponseEntity<ProjetResponse> create(@Valid @RequestBody ProjetRequest req) {
        return ResponseEntity.ok(service.create(req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjetResponse> update(@PathVariable Long id, @Valid @RequestBody ProjetRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}