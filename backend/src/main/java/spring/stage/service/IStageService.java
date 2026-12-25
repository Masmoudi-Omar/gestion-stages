package spring.stage.service;

import java.util.List;

import spring.stage.model.Stage;
import spring.stage.model.StatutStage;

/**
 * Cycle de vie d'un stage et regles de progression.
 *
 * Regles non respectees : IllegalStateException.
 * Donnees invalides : IllegalArgumentException.
 * Id inconnu : NoSuchElementException.
 */
public interface IStageService {

    /** Historique complet d'un etudiant, du stage le plus recent au plus ancien. */
    List<Stage> findByEtudiant(Long idEtudiant);

    /** Stage EN_COURS de l'etudiant, ou null s'il n'en a pas. */
    Stage findEnCours(Long idEtudiant);

    Stage findById(Long id);

    /** Stages encadres par un enseignant, du plus recent au plus ancien. */
    List<Stage> findByEncadrant(Long idEnseignant);

    /**
     * Cree un stage (statut EN_ATTENTE ou EN_COURS) et genere ses etapes par defaut.
     * Refuse un deuxieme stage EN_COURS pour le meme etudiant.
     */
    Stage creer(Stage stage);

    /** Rattache une entreprise d'accueil au stage. */
    Stage affecterEntreprise(Long idStage, Long idEntreprise);

    /**
     * Changement explicite de statut (ex. annulation par l'administration).
     * EN_COURS : un seul stage EN_COURS par etudiant.
     * TERMINE  : toutes les etapes doivent etre VALIDEE.
     */
    void changerStatut(Long idStage, StatutStage statut);

    /** Pourcentage d'etapes VALIDEE (0 a 100). */
    int calculerProgression(Long idStage);
}
