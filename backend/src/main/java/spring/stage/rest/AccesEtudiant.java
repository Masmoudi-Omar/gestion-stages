package spring.stage.rest;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Stage;
import spring.stage.repository.PersonneRepository;
import spring.stage.service.IStageService;

/**
 * Resout l'etudiant connecte a partir du username porte par le jeton JWT et
 * verifie qu'un stage lui appartient.
 *
 * La chaine de securite /api/** verifie deja ROLE_ETUDIANT ; ces controles
 * supplementaires empechent un etudiant d'atteindre le stage, l'etape ou le
 * livrable d'un autre en changeant l'id dans l'URL.
 */
@Component
public class AccesEtudiant {

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private IStageService stageService;

    public Etudiant etudiantConnecte(Principal principal) {
        if (principal == null)
            throw new AccessDeniedException("Authentification requise");
        Personne personne = personneRepos.findByUsername(principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable"));
        if (!(personne instanceof Etudiant etudiant))
            throw new AccessDeniedException("Espace reserve aux etudiants");
        return etudiant;
    }

    /** Le stage doit exister (404) et appartenir a l'etudiant connecte (403). */
    public Stage stageDeLEtudiant(Long idStage, Principal principal) {
        Etudiant etudiant = etudiantConnecte(principal);
        Stage stage = stageService.findById(idStage);
        if (stage.getEtudiant() == null || !stage.getEtudiant().getId().equals(etudiant.getId()))
            throw new AccessDeniedException("Ce stage ne vous appartient pas");
        return stage;
    }

    public void verifierProprietaire(Stage stage, Principal principal) {
        Etudiant etudiant = etudiantConnecte(principal);
        if (stage == null || stage.getEtudiant() == null
                || !stage.getEtudiant().getId().equals(etudiant.getId()))
            throw new AccessDeniedException("Ce stage ne vous appartient pas");
    }
}
