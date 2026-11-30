package jwt.gestion.utilisateur.service.projet;

import jwt.gestion.utilisateur.dto.projet.ProjetRequest;
import jwt.gestion.utilisateur.dto.projet.ProjetResponse;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.enums.StatutProjet;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.model.projet.ProjetDocument;
import jwt.gestion.utilisateur.model.ref.Commune;
import jwt.gestion.utilisateur.model.ref.District;
import jwt.gestion.utilisateur.model.ref.Ministere;
import jwt.gestion.utilisateur.model.ref.Region;
import jwt.gestion.utilisateur.repository.CommuneRepository;
import jwt.gestion.utilisateur.repository.DistrictRepository;
import jwt.gestion.utilisateur.repository.MinistereRepository;
import jwt.gestion.utilisateur.repository.PhotoTerrainRepository;
import jwt.gestion.utilisateur.repository.ProjetDocumentRepository;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.repository.RegionRepository;
import jwt.gestion.utilisateur.repository.SuiviBudgetaireRepository;
import jwt.gestion.utilisateur.repository.SuiviTrimestrielRepository;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import jwt.gestion.utilisateur.service.scope.ScopeService;
import jwt.gestion.utilisateur.util.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProjetService {

    private final ProjetRepository projetRepository;
    private final MinistereRepository ministereRepository;
    private final RegionRepository regionRepository;
    private final DistrictRepository districtRepository;
    private final CommuneRepository communeRepository;

    // ✅ AJOUT: repos dépendances
    private final SuiviTrimestrielRepository suiviTrimestrielRepository;
    private final PhotoTerrainRepository photoTerrainRepository;
    private final SuiviBudgetaireRepository suiviBudgetaireRepository;
    private final ProjetDocumentRepository projetDocumentRepository;
    private final FileStorageService storage;

    private final JournalMetierService journal;
    private final ScopeService scopeService;

    public ProjetService(ProjetRepository projetRepository,
                         MinistereRepository ministereRepository,
                         RegionRepository regionRepository,
                         DistrictRepository districtRepository,
                         CommuneRepository communeRepository,
                         SuiviTrimestrielRepository suiviTrimestrielRepository,
                         PhotoTerrainRepository photoTerrainRepository,
                         SuiviBudgetaireRepository suiviBudgetaireRepository,
                         ProjetDocumentRepository projetDocumentRepository,
                         FileStorageService storage,
                         JournalMetierService journal,
                         ScopeService scopeService) {
        this.projetRepository = projetRepository;
        this.ministereRepository = ministereRepository;
        this.regionRepository = regionRepository;
        this.districtRepository = districtRepository;
        this.communeRepository = communeRepository;

        this.suiviTrimestrielRepository = suiviTrimestrielRepository;
        this.photoTerrainRepository = photoTerrainRepository;
        this.suiviBudgetaireRepository = suiviBudgetaireRepository;
        this.projetDocumentRepository = projetDocumentRepository;
        this.storage = storage;

        this.journal = journal;
        this.scopeService = scopeService;
    }

    public ProjetResponse create(ProjetRequest req) {
        Long forcedMinistereId = scopeService.currentMinistereIdOrNull();
        if (forcedMinistereId != null) {
            req.setMinistereId(forcedMinistereId);
        }

        Projet p = new Projet();
        apply(p, req, true);
        projetRepository.save(p);

        journal.record("PROJET", p.getId(), "CREATE", "Projet créé: " + safe(p.getIntitule()));
        return toResponse(p);
    }

    public ProjetResponse update(Long id, ProjetRequest req) {
        Projet p = scopeService.loadProjetForWrite(id);

        Long forcedMinistereId = scopeService.currentMinistereIdOrNull();
        if (forcedMinistereId != null) {
            req.setMinistereId(forcedMinistereId);
        }

        apply(p, req, false);

        journal.record("PROJET", p.getId(), "UPDATE", "Projet modifié: " + safe(p.getIntitule()));
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public ProjetResponse get(Long id) {
        Projet p = scopeService.loadProjetForRead(id);
        return toResponse(p);
    }

    /**
     * ✅ DELETE PROJET (corrigé)
     * Supprime d'abord toutes les dépendances pour éviter 409 (FK).
     */
    public void delete(Long id) {
        // Scoping: write
        Projet p = scopeService.loadProjetForWrite(id);

        // 1) Documents projet (DB + fichiers sur disque)
        List<ProjetDocument> docs = projetDocumentRepository.findByProjetIdOrderByUploadedAtDesc(id);
        for (ProjetDocument d : docs) {
            try {
                if (d.getStoragePath() != null) storage.delete(d.getStoragePath());
            } catch (Exception ignored) {
                // on ne bloque pas la suppression si un fichier manque déjà
            }
        }
        if (!docs.isEmpty()) {
            projetDocumentRepository.deleteAllInBatch(docs);
        }

        // 2) Photos terrain liées aux suivis trimestriels
        List<Long> suiviIds = suiviTrimestrielRepository.findIdsByProjetId(id);
        if (!suiviIds.isEmpty()) {
            photoTerrainRepository.deleteBySuiviIdIn(suiviIds);
            // 3) Suivis trimestriels
            suiviTrimestrielRepository.deleteByProjetId(id);
        }

        // 4) Suivi budgétaire
        suiviBudgetaireRepository.deleteByProjetId(id);

        // 5) Projet
        projetRepository.delete(p);

        // Journal après succès
        journal.record("PROJET", id, "DELETE", "Projet supprimé id=" + id);
    }

    @Transactional(readOnly = true)
    public List<ProjetResponse> list(Long ministereId, Long regionId, Long districtId, Long communeId) {
        Long forcedMinistereId = scopeService.currentMinistereIdOrNull();
        if (forcedMinistereId != null) {
            ministereId = forcedMinistereId;
        }

        List<Projet> list;
        if (communeId != null) list = projetRepository.findByCommuneId(communeId);
        else if (districtId != null) list = projetRepository.findByDistrictId(districtId);
        else if (regionId != null) list = projetRepository.findByRegionId(regionId);
        else if (ministereId != null) list = projetRepository.findByMinistereId(ministereId);
        else list = projetRepository.findAll();

        list = scopeService.filterProjetsForCurrentUser(list);
        return list.stream().map(this::toResponse).toList();
    }

    private void apply(Projet p, ProjetRequest req, boolean createMode) {

        if (createMode) {
            if (req.getIntitule() == null || req.getIntitule().trim().isBlank()) {
                throw new BadRequestException("intitule is required");
            }
            p.setIntitule(req.getIntitule().trim());
        } else {
            if (req.getIntitule() != null) {
                String v = req.getIntitule().trim();
                if (v.isBlank()) throw new BadRequestException("intitule cannot be blank");
                p.setIntitule(v);
            }
        }

        if (createMode || req.getDescription() != null) p.setDescription(req.getDescription());
        if (createMode || req.getBudgetInitial() != null) p.setBudgetInitial(req.getBudgetInitial());
        if (createMode || req.getDateDebutPrevue() != null) p.setDateDebutPrevue(req.getDateDebutPrevue());
        if (createMode || req.getDateFinPrevue() != null) p.setDateFinPrevue(req.getDateFinPrevue());
        if (createMode || req.getLatitude() != null) p.setLatitude(req.getLatitude());
        if (createMode || req.getLongitude() != null) p.setLongitude(req.getLongitude());

        if (req.getStatut() != null) {
            p.setStatut(req.getStatut());
        } else if (createMode && p.getStatut() == null) {
            p.setStatut(StatutProjet.EN_COURS);
        }

        if (createMode && req.getMinistereId() == null) throw new BadRequestException("ministereId is required");
        if (createMode && req.getRegionId() == null) throw new BadRequestException("regionId is required");
        if (createMode && req.getDistrictId() == null) throw new BadRequestException("districtId is required");
        if (createMode && req.getCommuneId() == null) throw new BadRequestException("communeId is required");

        if (req.getMinistereId() != null) {
            Ministere m = ministereRepository.findById(req.getMinistereId())
                    .orElseThrow(() -> new NotFoundException("Ministere not found"));
            p.setMinistere(m);
        }

        if (req.getRegionId() != null) {
            Region r = regionRepository.findById(req.getRegionId())
                    .orElseThrow(() -> new NotFoundException("Region not found"));
            p.setRegion(r);
        }

        if (req.getDistrictId() != null) {
            District d = districtRepository.findById(req.getDistrictId())
                    .orElseThrow(() -> new NotFoundException("District not found"));
            p.setDistrict(d);
        }

        if (req.getCommuneId() != null) {
            Commune c = communeRepository.findById(req.getCommuneId())
                    .orElseThrow(() -> new NotFoundException("Commune not found"));
            p.setCommune(c);
        }

        try {
            if (p.getDistrict() != null && p.getDistrict().getRegion() != null && p.getRegion() != null) {
                if (!p.getDistrict().getRegion().getId().equals(p.getRegion().getId())) {
                    throw new BadRequestException("districtId must belong to regionId");
                }
            }
            if (p.getCommune() != null && p.getCommune().getDistrict() != null && p.getDistrict() != null) {
                if (!p.getCommune().getDistrict().getId().equals(p.getDistrict().getId())) {
                    throw new BadRequestException("communeId must belong to districtId");
                }
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception ignored) {
        }
    }

    private ProjetResponse toResponse(Projet p) {
        return ProjetResponse.builder()
                .id(p.getId())
                .intitule(p.getIntitule())
                .description(p.getDescription())
                .statut(p.getStatut())
                .budgetInitial(p.getBudgetInitial())
                .dateDebutPrevue(p.getDateDebutPrevue())
                .dateFinPrevue(p.getDateFinPrevue())
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())

                .ministereId(p.getMinistere() != null ? p.getMinistere().getId() : null)
                .ministereNom(p.getMinistere() != null ? p.getMinistere().getNom() : null)

                .regionId(p.getRegion() != null ? p.getRegion().getId() : null)
                .regionNom(p.getRegion() != null ? p.getRegion().getNom() : null)

                .districtId(p.getDistrict() != null ? p.getDistrict().getId() : null)
                .districtNom(p.getDistrict() != null ? p.getDistrict().getNom() : null)

                .communeId(p.getCommune() != null ? p.getCommune().getId() : null)
                .communeNom(p.getCommune() != null ? p.getCommune().getNom() : null)
                .build();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}