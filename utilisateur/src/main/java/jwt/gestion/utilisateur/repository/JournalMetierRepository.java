package jwt.gestion.utilisateur.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import jwt.gestion.utilisateur.journal.JournalMetier;

public interface JournalMetierRepository extends JpaRepository<JournalMetier, Long> {

    Page<JournalMetier> findAllByOrderByTimestampDesc(Pageable pageable);

    Page<JournalMetier> findByActorUsernameContainingIgnoreCaseOrderByTimestampDesc(String actorUsername, Pageable pageable);

    Page<JournalMetier> findByEntityTypeAndEntityIdOrderByTimestampDesc(String entityType, Long entityId, Pageable pageable);
}