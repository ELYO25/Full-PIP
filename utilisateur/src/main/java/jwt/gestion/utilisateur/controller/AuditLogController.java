package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.model.audit.AuditLog;
import jwt.gestion.utilisateur.service.audit.AuditLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/logs")
public class AuditLogController {

    private final AuditLogService service;

    public AuditLogController(AuditLogService service) {
        this.service = service;
    }

    // GET /api/logs?page=0&size=20&username=admin
    @GetMapping
    public ResponseEntity<Page<AuditLog>> page(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String username
    ) {
        return ResponseEntity.ok(service.page(username, PageRequest.of(page, size)));
    }
}