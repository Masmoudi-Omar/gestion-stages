package spring.stage.rest;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import spring.stage.dto.LivrableDTO;
import spring.stage.dto.Mapper;
import spring.stage.model.Livrable;
import spring.stage.service.ILivrableService;

/**
 * Livrables (liens) deposes par l'etudiant connecte : liste, ajout,
 * modification et suppression. Aucun fichier n'est transfere, uniquement
 * un titre, une description et une URL http(s).
 */
@RestController
public class LivrableRestController {

    @Autowired
    private ILivrableService livrableService;

    @Autowired
    private AccesEtudiant acces;

    /** GET /api/stages/{id}/livrables : livrables du stage, du plus recent au plus ancien. */
    @GetMapping("/api/stages/{id}/livrables")
    public List<LivrableDTO> livrables(@PathVariable Long id, Principal principal) {
        acces.stageDeLEtudiant(id, principal);
        return livrableService.findByStage(id).stream().map(Mapper::toDTO).toList();
    }

    /** POST /api/livrables : ajoute un livrable au stage indique par stageId. */
    @PostMapping("/api/livrables")
    public ResponseEntity<LivrableDTO> ajouter(@Valid @RequestBody LivrableDTO livrable,
            Principal principal) {
        acces.stageDeLEtudiant(livrable.stageId(), principal);
        Livrable cree = livrableService.ajouter(livrable.stageId(), Mapper.toEntity(livrable));
        return ResponseEntity.status(HttpStatus.CREATED).body(Mapper.toDTO(cree));
    }

    /** PUT /api/livrables/{id} : modifie titre, description et lien du livrable. */
    @PutMapping("/api/livrables/{id}")
    public LivrableDTO modifier(@PathVariable Long id,
            @Valid @RequestBody LivrableDTO livrable, Principal principal) {
        Livrable existant = livrableService.findById(id);
        acces.verifierProprietaire(existant.getStage(), principal);
        return Mapper.toDTO(livrableService.modifier(id, Mapper.toEntity(livrable)));
    }

    /** DELETE /api/livrables/{id} : supprime le livrable. */
    @DeleteMapping("/api/livrables/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id, Principal principal) {
        Livrable existant = livrableService.findById(id);
        acces.verifierProprietaire(existant.getStage(), principal);
        livrableService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
