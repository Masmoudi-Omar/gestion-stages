package spring.stage.rest;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import spring.stage.dto.EtapeDTO;
import spring.stage.dto.Mapper;
import spring.stage.model.Etape;
import spring.stage.service.IEtapeService;

/**
 * Etapes de progression : consultation et soumission par l'etudiant connecte.
 * La validation et le rejet restent des actions de l'enseignant (SSR).
 */
@RestController
public class EtapeRestController {

    @Autowired
    private IEtapeService etapeService;

    @Autowired
    private AccesEtudiant acces;

    /** GET /api/stages/{id}/etapes : etapes du stage, triees par ordre croissant. */
    @GetMapping("/api/stages/{id}/etapes")
    public List<EtapeDTO> etapes(@PathVariable Long id, Principal principal) {
        acces.stageDeLEtudiant(id, principal);
        return etapeService.findByStage(id).stream().map(Mapper::toDTO).toList();
    }

    /** PUT /api/etapes/{id}/soumettre : EN_ATTENTE ou REJETEE -> SOUMISE. */
    @PutMapping("/api/etapes/{id}/soumettre")
    public EtapeDTO soumettre(@PathVariable Long id, Principal principal) {
        Etape etape = etapeService.findById(id);
        acces.verifierProprietaire(etape.getStage(), principal);
        return Mapper.toDTO(etapeService.soumettre(id));
    }
}
