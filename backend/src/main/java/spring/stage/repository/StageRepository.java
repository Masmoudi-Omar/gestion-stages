package spring.stage.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.model.StatutStage;

public interface StageRepository extends JpaRepository<Stage, Long> {

    // L'historique d'un etudiant, du plus recent au plus ancien
    List<Stage> findByEtudiantOrderByDateDebutDesc(Etudiant etudiant);

    // Prevu pour EN_COURS (un seul par etudiant). Leve une exception si
    // plusieurs stages correspondent, ce qui est possible avec TERMINE.
    // Renvoie null si aucun stage ne correspond.
    Stage findByEtudiantAndStatut(Etudiant etudiant, StatutStage statut);

    List<Stage> findByEncadrant(Enseignant encadrant);

    // Stages a affecter par l'administrateur
    List<Stage> findByEncadrantIsNull();

    // Statistiques
    long countByStatut(StatutStage statut);

    long countByEntreprise(Entreprise entreprise);

    long countByEncadrant(Enseignant encadrant);
}
