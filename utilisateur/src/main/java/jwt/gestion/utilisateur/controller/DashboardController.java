package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.dto.dashboard.DashboardKpiResponse;
import jwt.gestion.utilisateur.dto.dashboard.DashboardRegionKpiResponse;
import jwt.gestion.utilisateur.dto.dashboard.DashboardStatutCountResponse;
import jwt.gestion.utilisateur.dto.dashboard.DashboardMinistereKpiResponse;
import jwt.gestion.utilisateur.service.dashboard.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/kpis")
    public ResponseEntity<DashboardKpiResponse> kpis() {
        return ResponseEntity.ok(service.kpis());
    }

    // GET /api/dashboard/by-statut
    @GetMapping("/by-statut")
    public ResponseEntity<List<DashboardStatutCountResponse>> byStatut() {
        return ResponseEntity.ok(service.byStatut());
    }

    // GET /api/dashboard/by-region?limit=10
    @GetMapping("/by-region")
    public ResponseEntity<List<DashboardRegionKpiResponse>> byRegion(@RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(service.byRegionTop(limit));
    }
    
    // GET /api/dashboard/by-ministere?limit=10  (ADMIN)
    @GetMapping("/by-ministere")
    public ResponseEntity<List<DashboardMinistereKpiResponse>> byMinistere(@RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(service.byMinistereTop(limit));
    }
}