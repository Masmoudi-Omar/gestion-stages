package spring.stage.dto;

import spring.stage.model.StatutEtape;

/**
 * Representation REST d'une etape, miroir de l'interface Etape cote Angular.
 */
public record EtapeDTO(
        Long id,
        String libelle,
        int ordre,
        String dateEcheance,
        StatutEtape statut,
        String dateValidation,
        Long stageId) {
}
