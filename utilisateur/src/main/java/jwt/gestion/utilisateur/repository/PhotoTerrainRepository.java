package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.suivi.PhotoTerrain;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PhotoTerrainRepository extends JpaRepository<PhotoTerrain, Long> {
    List<PhotoTerrain> findBySuiviIdOrderByUploadedAtDesc(Long suiviId);
    void deleteBySuiviIdIn(Collection<Long> suiviIds);
}