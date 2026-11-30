package jwt.gestion.utilisateur.service.projet;

import jwt.gestion.utilisateur.dto.projet.ProjetDocumentResponse;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.enums.DocumentType;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.projet.ProjetDocument;
import jwt.gestion.utilisateur.repository.ProjetDocumentRepository;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import jwt.gestion.utilisateur.util.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@Transactional
public class ProjetDocumentService {

    private final ProjetRepository projetRepository;
    private final ProjetDocumentRepository docRepository;
    private final FileStorageService storage;
    private final ScopeService scopeService;
    private final JournalMetierService journal;

    public ProjetDocumentService(ProjetRepository projetRepository,
                                 ProjetDocumentRepository docRepository,
                                 FileStorageService storage,
                                 ScopeService scopeService,
                                 JournalMetierService journal) {
        this.projetRepository = projetRepository;
        this.docRepository = docRepository;
        this.storage = storage;
        this.scopeService = scopeService;
        this.journal = journal;
    }

    public ProjetDocumentResponse upload(Long projetId, DocumentType type, String commentaire, MultipartFile file) {
        if (type == null) throw new BadRequestException("type is required");
        if (file == null || file.isEmpty()) throw new BadRequestException("file is required");

        // Scoping write : MINISTERE uniquement ses projets
        Projet projet = scopeService.loadProjetForWrite(projetId);

        var stored = storage.store(file, "projets/" + projetId);

        ProjetDocument doc = new ProjetDocument();
        doc.setProjet(projet);
        doc.setType(type);
        doc.setCommentaire(commentaire);

        doc.setOriginalName(stored.originalName());
        doc.setStoredName(stored.storedName());
        doc.setContentType(stored.contentType());
        doc.setSize(stored.size());
        doc.setStoragePath(stored.relativePath());

        docRepository.save(doc);

        journal.record("PROJET", projetId, "UPLOAD_DOCUMENT",
                "Document ajouté type=" + type + " docId=" + doc.getId());

        return toResponse(doc);
    }

    @Transactional(readOnly = true)
    public List<ProjetDocumentResponse> list(Long projetId) {
        // Scoping read
        scopeService.loadProjetForRead(projetId);

        if (!projetRepository.existsById(projetId)) throw new NotFoundException("Projet not found");

        return docRepository.findByProjetIdOrderByUploadedAtDesc(projetId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Resource downloadResource(Long docId) {
        ProjetDocument doc = docRepository.findById(docId)
                .orElseThrow(() -> new NotFoundException("Document not found"));

        // Scoping read via projet doc
        scopeService.loadProjetForRead(doc.getProjet().getId());

        journal.record("PROJET", doc.getProjet().getId(), "DOWNLOAD_DOCUMENT",
                "Document téléchargé docId=" + docId);

        return storage.loadAsResource(doc.getStoragePath());
    }

    @Transactional(readOnly = true)
    public ProjetDocument getEntity(Long docId) {
        ProjetDocument doc = docRepository.findById(docId)
                .orElseThrow(() -> new NotFoundException("Document not found"));

        scopeService.loadProjetForRead(doc.getProjet().getId());
        return doc;
    }

    public void delete(Long docId) {
        ProjetDocument doc = docRepository.findById(docId)
                .orElseThrow(() -> new NotFoundException("Document not found"));

        // Scoping write
        scopeService.loadProjetForWrite(doc.getProjet().getId());

        storage.delete(doc.getStoragePath());
        docRepository.delete(doc);

        journal.record("PROJET", doc.getProjet().getId(), "DELETE_DOCUMENT",
                "Document supprimé docId=" + docId);
    }

    private ProjetDocumentResponse toResponse(ProjetDocument doc) {
        return ProjetDocumentResponse.builder()
                .id(doc.getId())
                .projetId(doc.getProjet().getId())
                .type(doc.getType())
                .commentaire(doc.getCommentaire())
                .originalName(doc.getOriginalName())
                .contentType(doc.getContentType())
                .size(doc.getSize())
                .uploadedAt(doc.getUploadedAt())
                .downloadUrl("/api/projets/documents/" + doc.getId() + "/download")
                .build();
    }
}