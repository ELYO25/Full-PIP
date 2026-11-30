package jwt.gestion.utilisateur.controller;

import jwt.gestion.utilisateur.dto.projet.ProjetDocumentResponse;
import jwt.gestion.utilisateur.model.enums.DocumentType;
import jwt.gestion.utilisateur.model.projet.ProjetDocument;
import jwt.gestion.utilisateur.service.projet.ProjetDocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/projets")
public class ProjetDocumentController {

    private final ProjetDocumentService service;

    public ProjetDocumentController(ProjetDocumentService service) {
        this.service = service;
    }

    // LIST: GET /api/projets/{projetId}/documents
    @GetMapping("/{projetId}/documents")
    public ResponseEntity<List<ProjetDocumentResponse>> list(@PathVariable Long projetId) {
        return ResponseEntity.ok(service.list(projetId));
    }

    // UPLOAD: POST /api/projets/{projetId}/documents (multipart)
    @PostMapping(value = "/{projetId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProjetDocumentResponse> upload(
            @PathVariable Long projetId,
            @RequestParam DocumentType type,
            @RequestParam(required = false) String commentaire,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(service.upload(projetId, type, commentaire, file));
    }

    // DOWNLOAD: GET /api/projets/documents/{docId}/download
    @GetMapping("/documents/{docId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long docId) {
        ProjetDocument doc = service.getEntity(docId);
        Resource res = service.downloadResource(docId);

        MediaType mt = (doc.getContentType() != null && !doc.getContentType().isBlank())
                ? MediaType.parseMediaType(doc.getContentType())
                : MediaType.APPLICATION_OCTET_STREAM;

        return ResponseEntity.ok()
                .contentType(mt)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + doc.getOriginalName().replace("\"", "") + "\"")
                .body(res);
    }

    // DELETE: DELETE /api/projets/documents/{docId}
    @DeleteMapping("/documents/{docId}")
    public ResponseEntity<Void> delete(@PathVariable Long docId) {
        service.delete(docId);
        return ResponseEntity.noContent().build();
    }
}