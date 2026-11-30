package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.enums.Trimestre;
import jwt.gestion.utilisateur.model.suivi.SuiviTrimestriel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SuiviTrimestrielRepository extends JpaRepository<SuiviTrimestriel, Long> {
    List<SuiviTrimestriel> findByProjetIdOrderByAnneeDescTrimestreAsc(Long projetId);
    Optional<SuiviTrimestriel> findByProjetIdAndAnneeAndTrimestre(Long projetId, Integer annee, Trimestre trimestre);
    @Query("select count(s) from SuiviTrimestriel s")
    long countAll();

    @Query("select count(s) from SuiviTrimestriel s where s.valide = true")
    long countValides();

    @Query("select s from SuiviTrimestriel s order by s.projet.id asc, s.annee desc, s.trimestre desc")
    java.util.List<jwt.gestion.utilisateur.model.suivi.SuiviTrimestriel> findAllOrderByProjetAndLatest();
    
    Optional<SuiviTrimestriel> findTopByProjetIdOrderByAnneeDescTrimestreDesc(Long projetId);
    List<SuiviTrimestriel> findByProjetIdIn(java.util.Collection<Long> projetIds);
    
    @Query("select s.id from SuiviTrimestriel s where s.projet.id = :projetId")
    List<Long> findIdsByProjetId(@Param("projetId") Long projetId);

    void deleteByProjetId(Long projetId);
}