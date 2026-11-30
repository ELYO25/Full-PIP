package jwt.gestion.utilisateur.service.user;

import jwt.gestion.utilisateur.dto.users.*;
import jwt.gestion.utilisateur.exception.BadRequestException;
import jwt.gestion.utilisateur.exception.NotFoundException;
import jwt.gestion.utilisateur.model.auth.Utilisateur;
import jwt.gestion.utilisateur.model.enums.RoleName;
import jwt.gestion.utilisateur.repository.UtilisateurRepository;
import jwt.gestion.utilisateur.security.SecurityUtils;
import jwt.gestion.utilisateur.service.journal.JournalMetierService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UtilisateurRepository repo;
    private final PasswordEncoder encoder;
    private final JournalMetierService journal;

    public UserService(UtilisateurRepository repo, PasswordEncoder encoder, JournalMetierService journal) {
        this.repo = repo;
        this.encoder = encoder;
        this.journal = journal;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return repo.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        Utilisateur u = repo.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        return toResponse(u);
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        String username = jwt.gestion.utilisateur.security.SecurityUtils.currentUsername();
        if (username == null) throw new jwt.gestion.utilisateur.exception.BadRequestException("Unauthorized");

        Utilisateur u = repo.findByUsername(username)
                .orElseThrow(() -> new jwt.gestion.utilisateur.exception.NotFoundException("User not found"));

        if (!u.isEnabled()) throw new jwt.gestion.utilisateur.exception.BadRequestException("Account disabled");

        return toResponse(u);
    }
    
    public UserResponse create(UserCreateRequest req) {
        if (req.getUsername() == null || req.getUsername().trim().isBlank()) {
            throw new BadRequestException("username is required");
        }
        if (req.getPassword() == null || req.getPassword().trim().length() < 6) {
            throw new BadRequestException("password must be at least 6 chars");
        }
        if (req.getRole() == null) throw new BadRequestException("role is required");

        String username = req.getUsername().trim();
        if (repo.existsByUsername(username)) throw new BadRequestException("username already exists");

        // règle métier : MINISTERE doit avoir ministereId
        if (req.getRole() == RoleName.MINISTERE && req.getMinistereId() == null) {
            throw new BadRequestException("ministereId is required for role MINISTERE");
        }

        Utilisateur u = new Utilisateur();
        u.setUsername(username);
        u.setPassword(encoder.encode(req.getPassword()));
        u.setRole(req.getRole());
        u.setNomComplet(safeTrim(req.getNomComplet()));
        u.setEmail(safeTrim(req.getEmail()));
        u.setMinistereId(req.getMinistereId());
        u.setEnabled(req.getEnabled() == null || req.getEnabled());

        repo.save(u);

        journal.record("UTILISATEUR", u.getId(), "CREATE",
                "User created: " + u.getUsername() + " role=" + u.getRole());

        return toResponse(u);
    }

    public UserResponse update(Long id, UserUpdateRequest req) {
        Utilisateur u = repo.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        // rôle final = req.role si fourni, sinon rôle existant
        RoleName finalRole = (req.getRole() != null) ? req.getRole() : u.getRole();

        // règle métier : MINISTERE doit avoir ministereId (sur rôle final)
        Long finalMinistereId = (req.getMinistereId() != null) ? req.getMinistereId() : u.getMinistereId();
        if (finalRole == RoleName.MINISTERE && finalMinistereId == null) {
            throw new BadRequestException("ministereId is required for role MINISTERE");
        }

        if (req.getRole() != null) u.setRole(req.getRole());
        if (req.getNomComplet() != null) u.setNomComplet(safeTrim(req.getNomComplet()));
        if (req.getEmail() != null) u.setEmail(safeTrim(req.getEmail()));
        if (req.getMinistereId() != null) u.setMinistereId(req.getMinistereId());
        if (req.getEnabled() != null) u.setEnabled(req.getEnabled());

        journal.record("UTILISATEUR", u.getId(), "UPDATE",
                "User updated: " + u.getUsername() + " role=" + u.getRole() + " enabled=" + u.isEnabled());

        return toResponse(u);
    }

    public UserResponse setEnabled(Long id, boolean enabled) {
        Utilisateur u = repo.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        // sécurité minimale : éviter de se désactiver soi-même
        String me = SecurityUtils.currentUsername();
        if (me != null && me.equalsIgnoreCase(u.getUsername()) && !enabled) {
            throw new BadRequestException("You cannot disable your own account");
        }

        u.setEnabled(enabled);

        journal.record("UTILISATEUR", u.getId(), "STATUS",
                "User " + u.getUsername() + " enabled=" + enabled);

        return toResponse(u);
    }

    public void resetPassword(Long id, ResetPasswordRequest req) {
        Utilisateur u = repo.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        String np = req.getNewPassword();
        if (np == null || np.trim().length() < 6) throw new BadRequestException("newPassword must be at least 6 chars");

        u.setPassword(encoder.encode(np));

        journal.record("UTILISATEUR", u.getId(), "RESET_PASSWORD",
                "Password reset for user " + u.getUsername());
    }

    public void delete(Long id) {
        Utilisateur u = repo.findById(id).orElseThrow(() -> new NotFoundException("User not found"));

        String me = SecurityUtils.currentUsername();
        if (me != null && me.equalsIgnoreCase(u.getUsername())) {
            throw new BadRequestException("You cannot delete your own account");
        }

        repo.delete(u);

        journal.record("UTILISATEUR", id, "DELETE",
                "User deleted: " + u.getUsername());
    }

    private UserResponse toResponse(Utilisateur u) {
        return UserResponse.builder()
                .id(u.getId())
                .username(u.getUsername())
                .role(u.getRole())
                .enabled(u.isEnabled())
                .nomComplet(u.getNomComplet())
                .email(u.getEmail())
                .ministereId(u.getMinistereId())
                .build();
    }

    private String safeTrim(String s) {
        if (s == null) return null;
        String v = s.trim();
        return v.isBlank() ? null : v;
    }
}