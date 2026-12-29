package spring.stage.dto;

import spring.stage.model.StatutStage;

/**
 * Representation REST d'un stage, miroir de l'interface Stage cote Angular.
 * Les dates sont des chaines yyyy-MM-dd ; les relations sont des noms lisibles.
 */
public record StageDTO(
        Long id,
        String sujet,
        String dateDebut,
        String dateFin,
        StatutStage statut,
        String anneeUniversitaire,
        int progression,
        String entreprise,
        String villeEntreprise,
        String encadrant,
        String etudiant) {
}
