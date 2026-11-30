package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.suivi.SuiviBudgetaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SuiviBudgetaireRepository extends JpaRepository<SuiviBudgetaire, Long> {
	List<SuiviBudgetaire> findByProjetIdIn(java.util.Collection<Long> projetIds);
    Optional<SuiviBudgetaire> findByProjetId(Long projetId);
    boolean existsByProjetId(Long projetId);
    @Query("select coalesce(sum(s.budgetInitial),0) from SuiviBudgetaire s")
    double sumBudgetInitial();

    @Query("select coalesce(sum(s.budgetEngage),0) from SuiviBudgetaire s")
    double sumBudgetEngage();

    @Query("select coalesce(sum(s.budgetPaye),0) from SuiviBudgetaire s")
    double sumBudgetPaye();
    
    void deleteByProjetId(Long projetId);
}