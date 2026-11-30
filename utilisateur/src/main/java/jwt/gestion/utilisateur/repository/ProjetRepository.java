package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.enums.StatutProjet;
import jwt.gestion.utilisateur.model.projet.Projet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProjetRepository extends JpaRepository<Projet, Long> {
    List<Projet> findByMinistereId(Long ministereId);
    List<Projet> findByRegionId(Long regionId);
    List<Projet> findByDistrictId(Long districtId);
    List<Projet> findByCommuneId(Long communeId);
    long countByStatut(StatutProjet statut);
    @Query("select count(p) from Projet p")
    long countAll();
}