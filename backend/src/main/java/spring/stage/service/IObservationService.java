package spring.stage.service;

import java.util.List;

import spring.stage.model.Observation;

/**
 * Observations et recommandations redigees par l'enseignant sur un stage.
 *
 * Une observation ne se modifie plus une fois le stage TERMINE ou ANNULE
 * (IllegalStateException).
 * Donnees invalides : IllegalArgumentException.
 * Id inconnu : NoSuchElementException.
 */
public interface IObservationService {

    /** Observations d'un stage, de la plus recente a la plus ancienne. */
    List<Observation> findByStage(Long idStage);

    /** Observations ecrites par un enseignant. */
    List<Observation> findByAuteur(Long idEnseignant);

    Observation findById(Long id);

    /** Ajoute une observation ; le stage et l'auteur sont designes par leur id. */
    Observation ajouter(Long idStage, Long idAuteur, Observation observation);

    /** Modifie le contenu et le type ; auteur, stage et date ne changent pas. */
    Observation modifier(Long id, Observation observation);

    void supprimer(Long id);
}
