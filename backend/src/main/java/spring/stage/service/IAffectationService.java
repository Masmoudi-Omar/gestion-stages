package spring.stage.service;

import java.util.List;

import spring.stage.model.Stage;

/**
 * Affectation d'un enseignant encadrant a un stage (espace administrateur).
 */
public interface IAffectationService {

    /** Stages qui n'ont encore aucun encadrant. */
    List<Stage> findNonAffectes();

    /** Tous les stages, du plus recent au plus ancien, pour consultation. */
    List<Stage> findAll();

    Stage findById(Long id);

    /**
     * Affecte, ou reaffecte, un enseignant a un stage.
     * Stage ou enseignant inconnu : NoSuchElementException.
     * Identifiant manquant : IllegalArgumentException.
     */
    Stage affecter(Long idStage, Long idEnseignant);
}
