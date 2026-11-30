package jwt.gestion.utilisateur.controller;

import jakarta.validation.Valid;
import jwt.gestion.utilisateur.dto.suivi.*;
import jwt.gestion.utilisateur.model.suivi.PhotoTerrain;
import jwt.gestion.utilisateur.service.suivi.SuiviTrimestrielService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/trimestres")
public class SuiviTrimestrielController {

    private final SuiviTrimestrielService service;

    public SuiviTrimestrielController(SuiviTrimestrielService service) {
        this.service = service;
    }

    // -------------------- SUIVIS --------------------

    // LIST by projet: GET /api/trimestres/projets/{projetId}
    @GetMapping("/projets/{projetId}")
    public ResponseEntity<List<SuiviTrimestrielResponse>> listByProjet(@PathVariable Long projetId) {
        return ResponseEntity.ok(service.listByProjet(projetId));
    }

    // GET one: /api/trimestres/{suiviId}
    @GetMapping("/{suiviId}")
    public ResponseEntity<SuiviTrimestrielResponse> get(@PathVariable Long suiviId) {
        return ResponseEntity.ok(service.get(suiviId));
    }

    // CREATE: POST /api/trimestres/projets/{projetId}
    @PostMapping("/projets/{projetId}")
    public ResponseEntity<SuiviTrimestrielResponse> create(@PathVariable Long projetId,
                                                           @Valid @RequestBody SuiviTrimestrielRequest req) {
        return ResponseEntity.ok(service.create(projetId, req));
    }

    // UPDATE: PUT /api/trimestres/{suiviId}
    @PutMapping("/{suiviId}")
    public ResponseEntity<SuiviTrimestrielResponse> update(@PathVariable Long suiviId,
                                                           @Valid @RequestBody SuiviTrimestrielRequest req) {
        return ResponseEntity.ok(service.update(suiviId, req));
    }

    // DELETE: DELETE /api/trimestres/{suiviId}
    @DeleteMapping("/{suiviId}")
    public ResponseEntity<Void> delete(@PathVariable Long suiviId) {
        service.delete(suiviId);
        return ResponseEntity.noContent().build();
    }

    // VALIDATION: PUT /api/trimestres/{suiviId}/validation
    @PutMapping("/{suiviId}/validation")
    public ResponseEntity<SuiviTrimestrielResponse> validate(@PathVariable Long suiviId,
                                                             @Valid @RequestBody ValidationRequest req) {
        return ResponseEntity.ok(service.validate(suiviId, req));
    }
    
    

    // -------------------- PHOTOS --------------------

    // LIST photos: GET /api/trimestres/{suiviId}/photos
    @GetMapping("/{suiviId}/photos")
    public ResponseEntity<List<PhotoTerrainResponse>> listPhotos(@PathVariable Long suiviId) {
        return ResponseEntity.ok(service.listPhotos(suiviId));
    }

    // UPLOAD photo: POST /api/trimestres/{suiviId}/photos (multipart)
    @PostMapping(value = "/{suiviId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoTerrainResponse> uploadPhoto(
            @PathVariable Long suiviId,
            @RequestParam(required = false) String commentaire,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(service.uploadPhoto(suiviId, commentaire, file));
    }

 // DOWNLOAD photo: GET /api/trimestres/photos/{photoId}/download
    @GetMapping("/photos/{photoId}/download")
    public ResponseEntity<Resource> downloadPhoto(@PathVariable Long photoId) {
        PhotoTerrain p = service.getPhotoEntity(photoId);
        Resource res = service.downloadPhotoResource(photoId);

        MediaType mt = (p.getContentType() != null && !p.getContentType().isBlank())
                ? MediaType.parseMediaType(p.getContentType())
                : MediaType.APPLICATION_OCTET_STREAM;

        String safeName = (p.getOriginalName() == null ? "photo" : p.getOriginalName()).replace("\"", "");

        // ✅ inline si image/*, sinon attachment
        boolean inline = mt != null && "image".equalsIgnoreCase(mt.getType());
        String disposition = (inline ? "inline" : "attachment") + "; filename=\"" + safeName + "\"";

        return ResponseEntity.ok()
                .contentType(mt)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(res);
    }

    // DELETE photo: DELETE /api/trimestres/photos/{photoId}
    @DeleteMapping("/photos/{photoId}")
    public ResponseEntity<Void> deletePhoto(@PathVariable Long photoId) {
        service.deletePhoto(photoId);
        return ResponseEntity.noContent().build();
    }
}