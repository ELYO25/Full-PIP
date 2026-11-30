package jwt.gestion.utilisateur.model.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "audit_log", indexes = {
        @Index(name = "idx_audit_ts", columnList = "timestamp"),
        @Index(name = "idx_audit_user", columnList = "username"),
        @Index(name = "idx_audit_path", columnList = "path"),
        @Index(name = "idx_audit_status", columnList = "status")
})
@Getter
@Setter
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant timestamp = Instant.now();

    @Column(length = 80)
    private String username;

    @Column(length = 30)
    private String role;

    @Column(nullable = false, length = 10)
    private String httpMethod;

    @Column(nullable = false, length = 300)
    private String path;

    @Column(nullable = false)
    private int status;

    @Column(nullable = false)
    private boolean success;

    @Column
    private long durationMs;

    @Column(length = 80)
    private String ip;

    @Column(length = 2000)
    private String requestBody;

    @Column(length = 500)
    private String errorMessage;
}