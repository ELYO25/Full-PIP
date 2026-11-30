package jwt.gestion.utilisateur.controller;

import jakarta.validation.Valid;
import jwt.gestion.utilisateur.dto.ref.RefCreateRequest;
import jwt.gestion.utilisateur.dto.ref.RefResponse;
import jwt.gestion.utilisateur.service.ref.ReferentielService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ref")
public class ReferentielController {

    private final ReferentielService service;

    public ReferentielController(ReferentielService service) {
        this.service = service;
    }

    // ----- MINISTERES -----
    @GetMapping("/ministeres")
    public ResponseEntity<List<RefResponse>> listMinisteres() {
        return ResponseEntity.ok(service.listMinisteres());
    }

    @PostMapping("/ministeres")
    public ResponseEntity<RefResponse> createMinistere(@Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.createMinistere(req));
    }

    @PutMapping("/ministeres/{id}")
    public ResponseEntity<RefResponse> updateMinistere(@PathVariable Long id, @Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.updateMinistere(id, req));
    }

    @DeleteMapping("/ministeres/{id}")
    public ResponseEntity<Void> deleteMinistere(@PathVariable Long id) {
        service.deleteMinistere(id);
        return ResponseEntity.noContent().build();
    }

    // ----- REGIONS -----
    @GetMapping("/regions")
    public ResponseEntity<List<RefResponse>> listRegions() {
        return ResponseEntity.ok(service.listRegions());
    }

    @PostMapping("/regions")
    public ResponseEntity<RefResponse> createRegion(@Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.createRegion(req));
    }

    @PutMapping("/regions/{id}")
    public ResponseEntity<RefResponse> updateRegion(@PathVariable Long id, @Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.updateRegion(id, req));
    }

    @DeleteMapping("/regions/{id}")
    public ResponseEntity<Void> deleteRegion(@PathVariable Long id) {
        service.deleteRegion(id);
        return ResponseEntity.noContent().build();
    }

    // ----- DISTRICTS -----
    // /api/ref/districts?regionId=1 (optionnel)
    @GetMapping("/districts")
    public ResponseEntity<List<RefResponse>> listDistricts(@RequestParam(required = false) Long regionId) {
        return ResponseEntity.ok(service.listDistricts(regionId));
    }

    @PostMapping("/districts")
    public ResponseEntity<RefResponse> createDistrict(@Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.createDistrict(req));
    }

    @PutMapping("/districts/{id}")
    public ResponseEntity<RefResponse> updateDistrict(@PathVariable Long id, @Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.updateDistrict(id, req));
    }

    @DeleteMapping("/districts/{id}")
    public ResponseEntity<Void> deleteDistrict(@PathVariable Long id) {
        service.deleteDistrict(id);
        return ResponseEntity.noContent().build();
    }

    // ----- COMMUNES -----
    // /api/ref/communes?districtId=1 (optionnel)
    @GetMapping("/communes")
    public ResponseEntity<List<RefResponse>> listCommunes(@RequestParam(required = false) Long districtId) {
        return ResponseEntity.ok(service.listCommunes(districtId));
    }

    @PostMapping("/communes")
    public ResponseEntity<RefResponse> createCommune(@Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.createCommune(req));
    }

    @PutMapping("/communes/{id}")
    public ResponseEntity<RefResponse> updateCommune(@PathVariable Long id, @Valid @RequestBody RefCreateRequest req) {
        return ResponseEntity.ok(service.updateCommune(id, req));
    }

    @DeleteMapping("/communes/{id}")
    public ResponseEntity<Void> deleteCommune(@PathVariable Long id) {
        service.deleteCommune(id);
        return ResponseEntity.noContent().build();
    }
}