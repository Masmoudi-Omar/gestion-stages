package spring.stage.dto;

/**
 * Representation REST d'une observation, miroir de l'interface Observation cote Angular.
 */
public record ObservationDTO(
        Long id,
        String contenu,
        String type,
        String dateCreation,
        String auteur,
        Long stageId) {
}
