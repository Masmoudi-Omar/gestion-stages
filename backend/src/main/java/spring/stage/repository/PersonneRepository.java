package spring.stage.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Personne;

/**
 * Repository polymorphe : renvoie etudiants, enseignants et administrateurs.
 */
public interface PersonneRepository extends JpaRepository<Personne, Long> {

    // Utilise par la securite au moment du login
    Optional<Personne> findByUsername(String username);

    // role : nom complet, exemple "ROLE_ENSEIGNANT"
    List<Personne> findByRolesRoleOrderByNomAsc(String role);
}
