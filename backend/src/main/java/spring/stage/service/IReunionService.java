package spring.stage.service;

import java.util.List;

import spring.stage.model.Reunion;

/**
 * Reunions de suivi d'un stage.
 *
 * Regles non respectees : IllegalStateException.
 * Donnees invalides : IllegalArgumentException.
 * Id inconnu : NoSuchElementException.
 */
public interface IReunionService {

    /** Reunions d'un stage, de la plus recente a la plus ancienne. */
    List<Reunion> findByStage(Long idStage);

    Reunion findById(Long id);

    /** Ajoute une reunion au stage. La date est obligatoire. */
    Reunion ajouter(Long idStage, Reunion reunion);

    /** Modifie la date, la modalite et le compte rendu ; le stage ne change pas. */
    Reunion modifier(Long id, Reunion reunion);

    void supprimer(Long id);
}
