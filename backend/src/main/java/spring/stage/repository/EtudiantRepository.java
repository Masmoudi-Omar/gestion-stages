package spring.stage.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Etudiant;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    // Recherche paginee. IgnoreCase : LIKE est sensible a la casse sous PostgreSQL.
    // Le controleur entoure le mot cle de % : "%" + motCle + "%"
    Page<Etudiant> findByNomLikeIgnoreCase(String motCle, Pageable pageable);

    Optional<Etudiant> findByMatricule(String matricule);
}
