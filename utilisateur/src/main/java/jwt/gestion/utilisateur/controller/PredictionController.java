package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.dto.prediction.PredictionResponse;
import jwt.gestion.utilisateur.service.prediction.PredictionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/predictions")
public class PredictionController {

    private final PredictionService service;

    public PredictionController(PredictionService service) {
        this.service = service;
    }

    // GET /api/predictions/projet/{projetId}
    @GetMapping("/projet/{projetId}")
    public ResponseEntity<PredictionResponse> predictOne(@PathVariable Long projetId) {
        return ResponseEntity.ok(service.predictOne(projetId));
    }

    // GET /api/predictions
    @GetMapping
    public ResponseEntity<List<PredictionResponse>> predictAllVisible() {
        return ResponseEntity.ok(service.predictAllVisible());
    }
}