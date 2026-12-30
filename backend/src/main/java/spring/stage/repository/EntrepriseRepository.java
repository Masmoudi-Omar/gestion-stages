package spring.stage.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Entreprise;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    // Recherche paginee. IgnoreCase : LIKE est sensible a la casse sous PostgreSQL.
    // Le controleur entoure le mot cle de % : "%" + motCle + "%"
    Page<Entreprise> findByRaisonSocialeLikeIgnoreCase(String motCle, Pageable pageable);
}
