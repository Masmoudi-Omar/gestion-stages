package spring.stage.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Enseignant;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    // Recherche paginee. IgnoreCase : LIKE est sensible a la casse sous PostgreSQL.
    // Le controleur entoure le mot cle de % : "%" + motCle + "%"
    Page<Enseignant> findByNomLikeIgnoreCase(String motCle, Pageable pageable);
}
