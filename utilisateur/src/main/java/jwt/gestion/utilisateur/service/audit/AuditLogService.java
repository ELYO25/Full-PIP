package jwt.gestion.utilisateur.service.audit;

import jwt.gestion.utilisateur.model.audit.AuditLog;
import jwt.gestion.utilisateur.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository repo;

    public AuditLogService(AuditLogRepository repo) {
        this.repo = repo;
    }

    public AuditLog save(AuditLog log) {
        return repo.save(log);
    }

    public Page<AuditLog> page(String username, Pageable pageable) {
        if (username != null && !username.isBlank()) {
            return repo.findByUsernameContainingIgnoreCaseOrderByTimestampDesc(username.trim(), pageable);
        }
        return repo.findAllByOrderByTimestampDesc(pageable);
    }
}