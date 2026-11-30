package jwt.gestion.utilisateur.service.scope;

import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.auth.Utilisateur;
import jwt.gestion.utilisateur.model.enums.RoleName;
import jwt.gestion.utilisateur.model.projet.Projet;
import jwt.gestion.utilisateur.repository.ProjetRepository;
import jwt.gestion.utilisateur.repository.UtilisateurRepository;
import jwt.gestion.utilisateur.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ScopeService {

    private final UtilisateurRepository userRepo;
    private final ProjetRepository projetRepo;

    public ScopeService(UtilisateurRepository userRepo, ProjetRepository projetRepo) {
        this.userRepo = userRepo;
        this.projetRepo = projetRepo;
    }

    public Utilisateur currentUserOrNull() {
        String username = SecurityUtils.currentUsername();
        if (username == null) return null;
        Utilisateur u = userRepo.findByUsername(username).orElse(null);
        if (u == null) return null;

        // blocage des comptes désactivés
        if (!u.isEnabled()) return null;

        return u;
    }

    public Utilisateur requireCurrentUser() {
        Utilisateur u = currentUserOrNull();
        if (u == null) throw new BadRequestException("Unauthorized");
        return u;
    }

    public Long currentMinistereIdOrNull() {
        Utilisateur u = currentUserOrNull();
        if (u == null) return null;
        if (u.getRole() != RoleName.MINISTERE) return null;
        return u.getMinistereId();
    }

    public void requireProjetReadAccess(Projet p) {
        Utilisateur u = requireCurrentUser();

        if (u.getRole() == RoleName.MINISTERE) {
            if (u.getMinistereId() == null) throw new BadRequestException("Your account has no ministereId");

            Long mid = (p.getMinistere() != null ? p.getMinistere().getId() : null);
            if (mid == null || !mid.equals(u.getMinistereId())) {
                throw new NotFoundException("Projet not found"); // ne pas révéler l’existence
            }
        }
        // ADMIN/AUDITEUR/VISITEUR : pas de filtre ici (RBAC gère les endpoints)
    }

    public void requireProjetWriteAccess(Projet p) {
        // même règle que read pour MINISTERE, RBAC bloque AUDITEUR/VISITEUR en écriture
        requireProjetReadAccess(p);
    }

    public Projet loadProjetForRead(Long projetId) {
        Projet p = projetRepo.findById(projetId).orElseThrow(() -> new NotFoundException("Projet not found"));
        requireProjetReadAccess(p);
        return p;
    }

    public Projet loadProjetForWrite(Long projetId) {
        Projet p = projetRepo.findById(projetId).orElseThrow(() -> new NotFoundException("Projet not found"));
        requireProjetWriteAccess(p);
        return p;
    }

    public List<Projet> filterProjetsForCurrentUser(List<Projet> input) {
        Long ministereId = currentMinistereIdOrNull();
        if (ministereId == null) return input;

        return input.stream().filter(p -> {
            Long mid = p.getMinistere() != null ? p.getMinistere().getId() : null;
            return mid != null && mid.equals(ministereId);
        }).toList();
    }
}