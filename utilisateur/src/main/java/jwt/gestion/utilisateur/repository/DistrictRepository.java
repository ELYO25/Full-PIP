package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.ref.District;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DistrictRepository extends JpaRepository<District, Long> {
    Optional<District> findByCode(String code);
    boolean existsByCode(String code);
    List<District> findByRegionId(Long regionId);
}