package spring.stage.rest;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import spring.stage.dto.Mapper;
import spring.stage.dto.StageDTO;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.service.IStageService;

/**
 * Historique et detail des stages de l'etudiant connecte (JWT).
 * Tous les endpoints sont scopes a l'etudiant resolu depuis le jeton.
 */
@RestController
public class StageRestController {

    @Autowired
    private IStageService stageService;

    @Autowired
    private AccesEtudiant acces;

    /** GET /api/stages : historique complet, du stage le plus recent au plus ancien. */
    @GetMapping("/api/stages")
    public List<StageDTO> mesStages(Principal principal) {
        Etudiant etudiant = acces.etudiantConnecte(principal);
        return stageService.findByEtudiant(etudiant.getId()).stream()
                .map(stage -> Mapper.toDTO(stage, stageService.calculerProgression(stage.getId())))
                .toList();
    }

    /** GET /api/stages/{id} : detail d'un stage appartenant a l'etudiant connecte. */
    @GetMapping("/api/stages/{id}")
    public StageDTO detail(@PathVariable Long id, Principal principal) {
        Stage stage = acces.stageDeLEtudiant(id, principal);
        return Mapper.toDTO(stage, stageService.calculerProgression(stage.getId()));
    }
}
