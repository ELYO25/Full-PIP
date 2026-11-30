package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.ref.Commune;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommuneRepository extends JpaRepository<Commune, Long> {
    Optional<Commune> findByCode(String code);
    boolean existsByCode(String code);
    List<Commune> findByDistrictId(Long districtId);
}