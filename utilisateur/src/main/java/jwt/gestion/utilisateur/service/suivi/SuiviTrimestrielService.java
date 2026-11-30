package jwt.gestion.utilisateur.service.suivi;

import jwt.gestion.utilisateur.dto.suivi.*;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.enums.Trimestre;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.suivi.PhotoTerrain;
import jwt.gestion.utilisateur.model.suivi.SuiviTrimestriel;
import jwt.gestion.utilisateur.repository.PhotoTerrainRepository;
import jwt.gestion.utilisateur.repository.SuiviTrimestrielRepository;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import jwt.gestion.utilisateur.util.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class SuiviTrimestrielService {

    private final SuiviTrimestrielRepository suiviRepo;
    private final PhotoTerrainRepository photoRepo;
    private final FileStorageService storage;
    private final JournalMetierService journal;
    private final ScopeService scopeService;

    public SuiviTrimestrielService(SuiviTrimestrielRepository suiviRepo,
                                   PhotoTerrainRepository photoRepo,
                                   FileStorageService storage,
                                   JournalMetierService journal,
                                   ScopeService scopeService) {
        this.suiviRepo = suiviRepo;
        this.photoRepo = photoRepo;
        this.storage = storage;
        this.journal = journal;
        this.scopeService = scopeService;
    }

    // ---------- Suivi ----------
    public SuiviTrimestrielResponse create(Long projetId, SuiviTrimestrielRequest req) {
        // Scoping WRITE sur le projet
        Projet projet = scopeService.loadProjetForWrite(projetId);

        if (req.getAnnee() == null) throw new BadRequestException("annee is required");
        if (req.getTrimestre() == null) throw new BadRequestException("trimestre is required");

        // éviter doublon (projet + annee + trimestre)
        suiviRepo.findByProjetIdAndAnneeAndTrimestre(projetId, req.getAnnee(), req.getTrimestre())
                .ifPresent(x -> { throw new BadRequestException("Suivi trimestriel already exists for this projet/annee/trimestre"); });

        SuiviTrimestriel s = new SuiviTrimestriel();
        s.setProjet(projet);
        s.setAnnee(req.getAnnee());
        s.setTrimestre(req.getTrimestre());
        s.setTauxAvancement(req.getTauxAvancement());
        s.setCommentaire(req.getCommentaire());
        s.setValide(false);
        s.setCommentaireValidation(null);
        s.setCreatedAt(Instant.now());
        s.setUpdatedAt(Instant.now());

        suiviRepo.save(s);

        // JOURNAL (patch demandé)
        journal.record("SUIVI_TRIMESTRIEL", s.getId(), "CREATE",
                "Suivi " + s.getAnnee() + " " + s.getTrimestre() + " projetId=" + projetId);

        return toResponse(s, true);
    }

    public SuiviTrimestrielResponse update(Long suiviId, SuiviTrimestrielRequest req) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping WRITE via projet du suivi
        scopeService.loadProjetForWrite(s.getProjet().getId());

        if (s.isValide()) {
            throw new BadRequestException("Cannot update a validated trimestriel suivi");
        }

        // Si on change annee/trimestre => vérifier unicité
        Integer annee = req.getAnnee();
        Trimestre t = req.getTrimestre();
        if (annee != null && t != null) {
            suiviRepo.findByProjetIdAndAnneeAndTrimestre(s.getProjet().getId(), annee, t)
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(s.getId())) {
                            throw new BadRequestException("Another suivi exists for same projet/annee/trimestre");
                        }
                    });
            s.setAnnee(annee);
            s.setTrimestre(t);
        }

        if (req.getTauxAvancement() != null) s.setTauxAvancement(req.getTauxAvancement());
        if (req.getCommentaire() != null) s.setCommentaire(req.getCommentaire());
        s.setUpdatedAt(Instant.now());

        journal.record("SUIVI_TRIMESTRIEL", s.getId(), "UPDATE",
                "Suivi modifié: " + s.getAnnee() + " " + s.getTrimestre() + " suiviId=" + suiviId);

        return toResponse(s, true);
    }

    @Transactional(readOnly = true)
    public SuiviTrimestrielResponse get(Long suiviId) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping READ via projet du suivi
        scopeService.loadProjetForRead(s.getProjet().getId());

        return toResponse(s, true);
    }

    @Transactional(readOnly = true)
    public List<SuiviTrimestrielResponse> listByProjet(Long projetId) {
        // Scoping READ
        scopeService.loadProjetForRead(projetId);

        return suiviRepo.findByProjetIdOrderByAnneeDescTrimestreAsc(projetId).stream()
                .map(x -> toResponse(x, false)) // sans photos (performant)
                .toList();
    }

    public void delete(Long suiviId) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping WRITE
        scopeService.loadProjetForWrite(s.getProjet().getId());

        // supprimer photos + fichiers
        List<PhotoTerrain> photos = photoRepo.findBySuiviIdOrderByUploadedAtDesc(suiviId);
        for (PhotoTerrain p : photos) storage.delete(p.getStoragePath());
        photoRepo.deleteAll(photos);

        suiviRepo.delete(s);

        journal.record("SUIVI_TRIMESTRIEL", suiviId, "DELETE", "Suivi supprimé suiviId=" + suiviId);
    }

    // ---------- Validation ----------
    public SuiviTrimestrielResponse validate(Long suiviId, ValidationRequest req) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping WRITE (validation = action d’écriture)
        scopeService.loadProjetForWrite(s.getProjet().getId());

        s.setValide(Boolean.TRUE.equals(req.getValide()));
        s.setCommentaireValidation(req.getCommentaireValidation());
        s.setUpdatedAt(Instant.now());

        // IMPORTANT: persist
        suiviRepo.save(s);

        // JOURNAL (patch demandé)
        journal.record("SUIVI_TRIMESTRIEL", s.getId(), "VALIDATE",
                "Validation=" + s.isValide() + " suiviId=" + suiviId);

        return toResponse(s, true);
    }

    // ---------- Photos ----------
    public PhotoTerrainResponse uploadPhoto(Long suiviId, String commentaire, MultipartFile file) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping WRITE
        scopeService.loadProjetForWrite(s.getProjet().getId());

        if (s.isValide()) {
            throw new BadRequestException("Cannot add photo to a validated trimestriel suivi");
        }

        var stored = storage.store(file, "suivis/" + suiviId + "/photos");

        PhotoTerrain p = new PhotoTerrain();
        p.setSuivi(s);
        p.setCommentaire(commentaire);

        p.setOriginalName(stored.originalName());
        p.setStoredName(stored.storedName());
        p.setContentType(stored.contentType());
        p.setSize(stored.size());
        p.setStoragePath(stored.relativePath());

        photoRepo.save(p);

        journal.record("SUIVI_TRIMESTRIEL", s.getId(), "UPLOAD_PHOTO",
                "Photo ajoutée suiviId=" + suiviId + " photoId=" + p.getId());

        return toPhotoResponse(p);
    }

    @Transactional(readOnly = true)
    public List<PhotoTerrainResponse> listPhotos(Long suiviId) {
        SuiviTrimestriel s = suiviRepo.findById(suiviId)
                .orElseThrow(() -> new NotFoundException("Suivi trimestriel not found"));

        // Scoping READ
        scopeService.loadProjetForRead(s.getProjet().getId());

        return photoRepo.findBySuiviIdOrderByUploadedAtDesc(suiviId).stream()
                .map(this::toPhotoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Resource downloadPhotoResource(Long photoId) {
        PhotoTerrain p = photoRepo.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Photo not found"));

        // Scoping READ via projet
        scopeService.loadProjetForRead(p.getSuivi().getProjet().getId());

        return storage.loadAsResource(p.getStoragePath());
    }

    @Transactional(readOnly = true)
    public PhotoTerrain getPhotoEntity(Long photoId) {
        PhotoTerrain p = photoRepo.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Photo not found"));

        // Scoping READ
        scopeService.loadProjetForRead(p.getSuivi().getProjet().getId());

        return p;
    }

    public void deletePhoto(Long photoId) {
        PhotoTerrain p = photoRepo.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Photo not found"));

        // Scoping WRITE
        scopeService.loadProjetForWrite(p.getSuivi().getProjet().getId());

        storage.delete(p.getStoragePath());
        photoRepo.delete(p);

        journal.record("SUIVI_TRIMESTRIEL", p.getSuivi().getId(), "DELETE_PHOTO",
                "Photo supprimée photoId=" + photoId);
    }

    // ---------- Mapping ----------
    private SuiviTrimestrielResponse toResponse(SuiviTrimestriel s, boolean includePhotos) {
        List<PhotoTerrainResponse> photos = includePhotos
                ? photoRepo.findBySuiviIdOrderByUploadedAtDesc(s.getId()).stream().map(this::toPhotoResponse).toList()
                : null;

        return SuiviTrimestrielResponse.builder()
                .id(s.getId())
                .projetId(s.getProjet().getId())
                .annee(s.getAnnee())
                .trimestre(s.getTrimestre())
                .tauxAvancement(s.getTauxAvancement())
                .commentaire(s.getCommentaire())
                .valide(s.isValide())
                .commentaireValidation(s.getCommentaireValidation())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .photos(photos)
                .build();
    }

    private PhotoTerrainResponse toPhotoResponse(PhotoTerrain p) {
        return PhotoTerrainResponse.builder()
                .id(p.getId())
                .suiviId(p.getSuivi().getId())
                .commentaire(p.getCommentaire())
                .originalName(p.getOriginalName())
                .contentType(p.getContentType())
                .size(p.getSize())
                .uploadedAt(p.getUploadedAt())
                .downloadUrl("/api/trimestres/photos/" + p.getId() + "/download")
                .build();
    }
}