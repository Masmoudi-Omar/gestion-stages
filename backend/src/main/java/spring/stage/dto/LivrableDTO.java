package spring.stage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Representation REST d'un livrable, miroir de l'interface Livrable cote Angular.
 * Les memes champs servent au POST et au PUT : id et dateDepot sont ignores
 * par le service (l'id vient de l'URL en modification, la date est fixee a aujourd'hui).
 */
public record LivrableDTO(
        Long id,
        @NotBlank(message = "Le titre est obligatoire")
        @Size(min = 2, max = 100, message = "Le titre doit contenir entre 2 et 100 caracteres")
        String titre,
        @Size(max = 500, message = "La description ne doit pas depasser 500 caracteres")
        String description,
        @NotBlank(message = "Le lien est obligatoire")
        @Pattern(regexp = "https?://.+", message = "Le lien doit commencer par http:// ou https://")
        @Size(max = 500, message = "Le lien ne doit pas depasser 500 caracteres")
        String lien,
        String dateDepot,
        @NotNull(message = "Le stage est obligatoire")
        Long stageId) {
}
