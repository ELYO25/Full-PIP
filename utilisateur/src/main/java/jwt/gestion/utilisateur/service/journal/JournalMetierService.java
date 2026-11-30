package jwt.gestion.utilisateur.service.journal;


import jwt.gestion.utilisateur.journal.JournalMetier;
import jwt.gestion.utilisateur.repository.JournalMetierRepository;
import jwt.gestion.utilisateur.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class JournalMetierService {

    private final JournalMetierRepository repo;

    public JournalMetierService(JournalMetierRepository repo) {
        this.repo = repo;
    }

    public void record(String entityType, Long entityId, String action, String message) {
        JournalMetier j = new JournalMetier();
        j.setTimestamp(Instant.now());
        j.setActorUsername(SecurityUtils.currentUsername());
        j.setActorRole(SecurityUtils.currentRole());
        j.setEntityType(entityType);
        j.setEntityId(entityId);
        j.setAction(action);
        j.setMessage(truncate(message, 2000));

        // ne doit jamais casser l'API
        try { repo.save(j); } catch (Exception ignored) {}
    }

    public Page<JournalMetier> page(String actorUsername, Pageable pageable) {
        if (actorUsername != null && !actorUsername.isBlank()) {
            return repo.findByActorUsernameContainingIgnoreCaseOrderByTimestampDesc(actorUsername.trim(), pageable);
        }
        return repo.findAllByOrderByTimestampDesc(pageable);
    }

    public Page<JournalMetier> pageByEntity(String entityType, Long entityId, Pageable pageable) {
        return repo.findByEntityTypeAndEntityIdOrderByTimestampDesc(entityType, entityId, pageable);
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        if (s.length() <= max) return s;
        return s.substring(0, max) + "...(truncated)";
    }
}