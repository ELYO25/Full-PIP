package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.service.export.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    // GET /api/exports/projets.csv
    @GetMapping(value = "/projets.csv", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> exportProjetsCsv() {
        byte[] bytes = exportService.exportProjetsCsvBytes();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"projets.csv\"")
                .body(bytes);
    }

    // GET /api/exports/projets.xlsx
    @GetMapping(value = "/projets.xlsx", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportProjetsXlsx() {
        byte[] bytes = exportService.exportProjetsXlsx();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"projets.xlsx\"")
                .body(bytes);
    }
}