package jwt.gestion.utilisateur.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jwt.gestion.utilisateur.journal.JournalMetier;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;

@RestController
@RequestMapping("/api/journal")
public class JournalMetierController {

    private final JournalMetierService service;

    public JournalMetierController(JournalMetierService service) {
        this.service = service;
    }

    // GET /api/journal?page=0&size=20&actor=admin
    @GetMapping
    public ResponseEntity<Page<JournalMetier>> page(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false, name = "actor") String actorUsername
    ) {
        return ResponseEntity.ok(service.page(actorUsername, PageRequest.of(page, size)));
    }

    // GET /api/journal/entity?type=PROJET&id=1&page=0&size=20
    @GetMapping("/entity")
    public ResponseEntity<Page<JournalMetier>> pageByEntity(
            @RequestParam String type,
            @RequestParam Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.pageByEntity(type, id, PageRequest.of(page, size)));
    }
}