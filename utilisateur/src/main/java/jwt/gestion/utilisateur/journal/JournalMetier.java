package jwt.gestion.utilisateur.journal;



import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "journal_metier", indexes = {
        @Index(name = "idx_jm_ts", columnList = "timestamp"),
        @Index(name = "idx_jm_actor", columnList = "actorUsername"),
        @Index(name = "idx_jm_entity", columnList = "entityType,entityId"),
        @Index(name = "idx_jm_action", columnList = "action")
})
@Getter
@Setter
public class JournalMetier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant timestamp = Instant.now();

    @Column(length = 80)
    private String actorUsername;

    @Column(length = 30)
    private String actorRole;

    @Column(nullable = false, length = 60)
    private String entityType;   // ex: "PROJET", "SUIVI_TRIMESTRIEL", "BUDGET", "UTILISATEUR"

    @Column
    private Long entityId;       // id de l'entité concernée

    @Column(nullable = false, length = 40)
    private String action;       // ex: CREATE/UPDATE/DELETE/VALIDATE/UPLOAD

    @Column(length = 2000)
    private String message;      // court, lisible
}