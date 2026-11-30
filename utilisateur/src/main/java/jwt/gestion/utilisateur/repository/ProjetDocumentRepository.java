package jwt.gestion.utilisateur.repository;

import jwt.gestion.utilisateur.model.projet.ProjetDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjetDocumentRepository extends JpaRepository<ProjetDocument, Long> {
    List<ProjetDocument> findByProjetIdOrderByUploadedAtDesc(Long projetId);
}