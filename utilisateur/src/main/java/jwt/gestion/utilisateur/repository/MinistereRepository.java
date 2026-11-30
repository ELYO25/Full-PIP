package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.ref.Ministere;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MinistereRepository extends JpaRepository<Ministere, Long> {
    Optional<Ministere> findByCode(String code);
    boolean existsByCode(String code);
}