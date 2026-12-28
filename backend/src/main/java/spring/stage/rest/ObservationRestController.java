package spring.stage.rest;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import spring.stage.dto.Mapper;
import spring.stage.dto.ObservationDTO;
import spring.stage.service.IObservationService;

/**
 * Observations et recommandations redigees par l'encadrant : lecture seule
 * pour l'etudiant connecte.
 */
@RestController
public class ObservationRestController {

    @Autowired
    private IObservationService observationService;

    @Autowired
    private AccesEtudiant acces;

    /** GET /api/stages/{id}/observations : de la plus recente a la plus ancienne. */
    @GetMapping("/api/stages/{id}/observations")
    public List<ObservationDTO> observations(@PathVariable Long id, Principal principal) {
        acces.stageDeLEtudiant(id, principal);
        return observationService.findByStage(id).stream().map(Mapper::toDTO).toList();
    }
}
