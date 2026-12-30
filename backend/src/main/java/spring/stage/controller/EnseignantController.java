package spring.stage.controller;

import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import spring.stage.model.Enseignant;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Observation;
import spring.stage.model.Personne;
import spring.stage.model.Reunion;
import spring.stage.model.Stage;
import spring.stage.repository.PersonneRepository;
import spring.stage.service.IEtapeService;
import spring.stage.service.ILivrableService;
import spring.stage.service.IObservationService;
import spring.stage.service.IReunionService;
import spring.stage.service.IStageService;

/**
 * Espace de l'enseignant encadrant (SSR, Thymeleaf).
 *
 * La chaine de securite de /enseignant/** verifie le role ROLE_ENSEIGNANT.
 * Ce controleur verifie en plus que le stage demande appartient bien a
 * l'enseignant connecte : un encadrant ne doit pas lire ni modifier le stage
 * d'un collegue en changeant l'id dans l'URL.
 *
 * Attention aux noms de variables de chemin : Spring ajoute les variables
 * d'URI aux valeurs liees a un @ModelAttribute. Un chemin .../{id} serait
 * donc lie a la propriete id de l'entite du formulaire (Reunion, Observation).
 * D'ou les noms explicites idStage, idEtape, idReunion, idObservation.
 */
@Controller
@RequestMapping("/enseignant")
public class EnseignantController {

    @Autowired
    private IStageService stageService;

    @Autowired
    private IEtapeService etapeService;

    @Autowired
    private IReunionService reunionService;

    @Autowired
    private IObservationService observationService;

    @Autowired
    private ILivrableService livrableService;

    @Autowired
    private PersonneRepository personneRepos;

    /**
     * Liste les etudiants dont l'enseignant encadre au moins un stage,
     * avec l'historique complet de leurs stages et leur progression.
     */
    @GetMapping
    public String mesEtudiants(Model model, Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        List<Stage> stages = stageService.findByEncadrant(enseignant.getId());

        // LinkedHashMap : un etudiant n'apparait qu'une fois, dans l'ordre des stages.
        Map<Long, Etudiant> etudiants = new LinkedHashMap<Long, Etudiant>();
        Map<Long, List<Stage>> historiques = new LinkedHashMap<Long, List<Stage>>();
        Map<Long, Integer> progressions = new LinkedHashMap<Long, Integer>();
        for (Stage stage : stages) {
            Long idEtudiant = stage.getEtudiant().getId();
            if (!etudiants.containsKey(idEtudiant)) {
                etudiants.put(idEtudiant, stage.getEtudiant());
                List<Stage> historique = stageService.findByEtudiant(idEtudiant);
                historiques.put(idEtudiant, historique);
                for (Stage s : historique)
                    progressions.put(s.getId(), stageService.calculerProgression(s.getId()));
            }
        }

        model.addAttribute("enseignant", enseignant);
        model.addAttribute("etudiants", new ArrayList<Etudiant>(etudiants.values()));
        model.addAttribute("historiques", historiques);
        model.addAttribute("progressions", progressions);
        return "enseignant/mesEtudiants";
    }

    /** Fiche d'un stage encadre : etapes, reunions, observations, livrables. */
    @GetMapping("/stage/{idStage}")
    public String detailStage(@PathVariable Long idStage, Model model, Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stage", stage);
        model.addAttribute("etapes", etapeService.findByStage(idStage));
        model.addAttribute("livrables", livrableService.findByStage(idStage));
        model.addAttribute("reunions", reunionService.findByStage(idStage));
        model.addAttribute("observations", observationService.findByStage(idStage));
        model.addAttribute("progression", stageService.calculerProgression(idStage));
        return "enseignant/detailStage";
    }

    // ------------------------------------------------------------------
    // Etapes de progression
    // ------------------------------------------------------------------

    @GetMapping("/stage/{idStage}/etapes")
    public String etapes(@PathVariable Long idStage, Model model, Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stage", stage);
        model.addAttribute("etapes", etapeService.findByStage(idStage));
        model.addAttribute("progression", stageService.calculerProgression(idStage));
        return "enseignant/etapes";
    }

    @PostMapping("/etapes/{idEtape}/valider")
    public String validerEtape(@PathVariable Long idEtape, Principal principal,
            RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Etape etape = etapeService.findById(idEtape);
        stageDeLEnseignant(etape.getStage().getId(), enseignant);
        try {
            etapeService.valider(idEtape);
            ra.addFlashAttribute("message", "Etape validee : " + etape.getLibelle());
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/enseignant/stage/" + etape.getStage().getId() + "/etapes";
    }

    @PostMapping("/etapes/{idEtape}/rejeter")
    public String rejeterEtape(@PathVariable Long idEtape, Principal principal,
            RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Etape etape = etapeService.findById(idEtape);
        stageDeLEnseignant(etape.getStage().getId(), enseignant);
        try {
            etapeService.rejeter(idEtape);
            ra.addFlashAttribute("message", "Etape rejetee : " + etape.getLibelle());
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/enseignant/stage/" + etape.getStage().getId() + "/etapes";
    }

    // ------------------------------------------------------------------
    // Reunions de suivi
    // ------------------------------------------------------------------

    @GetMapping("/stage/{idStage}/reunions")
    public String reunions(@PathVariable Long idStage, Model model, Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stage", stage);
        model.addAttribute("reunions", reunionService.findByStage(idStage));
        return "enseignant/reunions";
    }

    @GetMapping("/stage/{idStage}/reunions/nouvelle")
    public String formNouvelleReunion(@PathVariable Long idStage, Model model,
            Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        model.addAttribute("reunion", new Reunion());
        preparerFormReunion(model, enseignant, stage, false,
                "/enseignant/stage/" + idStage + "/reunions/nouvelle");
        return "enseignant/formReunion";
    }

    @PostMapping("/stage/{idStage}/reunions/nouvelle")
    public String ajouterReunion(@PathVariable Long idStage,
            @Valid @ModelAttribute("reunion") Reunion reunion, BindingResult bindingResult,
            Model model, Principal principal, RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        if (bindingResult.hasErrors()) {
            preparerFormReunion(model, enseignant, stage, false,
                    "/enseignant/stage/" + idStage + "/reunions/nouvelle");
            return "enseignant/formReunion";
        }
        reunionService.ajouter(idStage, reunion);
        ra.addFlashAttribute("message", "Reunion ajoutee");
        return "redirect:/enseignant/stage/" + idStage + "/reunions";
    }

    @GetMapping("/reunions/{idReunion}/modifier")
    public String formModifierReunion(@PathVariable Long idReunion, Model model,
            Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Reunion reunion = reunionService.findById(idReunion);
        Stage stage = stageDeLEnseignant(reunion.getStage().getId(), enseignant);
        model.addAttribute("reunion", reunion);
        preparerFormReunion(model, enseignant, stage, true,
                "/enseignant/reunions/" + idReunion + "/modifier");
        return "enseignant/formReunion";
    }

    @PostMapping("/reunions/{idReunion}/modifier")
    public String modifierReunion(@PathVariable Long idReunion,
            @Valid @ModelAttribute("reunion") Reunion reunion, BindingResult bindingResult,
            Model model, Principal principal, RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Reunion existante = reunionService.findById(idReunion);
        Stage stage = stageDeLEnseignant(existante.getStage().getId(), enseignant);
        if (bindingResult.hasErrors()) {
            preparerFormReunion(model, enseignant, stage, true,
                    "/enseignant/reunions/" + idReunion + "/modifier");
            return "enseignant/formReunion";
        }
        reunionService.modifier(idReunion, reunion);
        ra.addFlashAttribute("message", "Reunion modifiee");
        return "redirect:/enseignant/stage/" + stage.getId() + "/reunions";
    }

    @PostMapping("/reunions/{idReunion}/supprimer")
    public String supprimerReunion(@PathVariable Long idReunion, Principal principal,
            RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Reunion reunion = reunionService.findById(idReunion);
        Stage stage = stageDeLEnseignant(reunion.getStage().getId(), enseignant);
        reunionService.supprimer(idReunion);
        ra.addFlashAttribute("message", "Reunion supprimee");
        return "redirect:/enseignant/stage/" + stage.getId() + "/reunions";
    }

    private void preparerFormReunion(Model model, Enseignant enseignant, Stage stage,
            boolean edition, String formAction) {
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stage", stage);
        model.addAttribute("edition", edition);
        model.addAttribute("formAction", formAction);
    }

    // ------------------------------------------------------------------
    // Observations et recommandations
    // ------------------------------------------------------------------

    @GetMapping("/stage/{idStage}/observations/nouvelle")
    public String formNouvelleObservation(@PathVariable Long idStage, Model model,
            Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        Observation observation = new Observation();
        observation.setType("observation");
        model.addAttribute("observation", observation);
        preparerFormObservation(model, enseignant, stage, false,
                "/enseignant/stage/" + idStage + "/observations/nouvelle");
        return "enseignant/formObservation";
    }

    @PostMapping("/stage/{idStage}/observations/nouvelle")
    public String ajouterObservation(@PathVariable Long idStage,
            @Valid @ModelAttribute("observation") Observation observation, BindingResult bindingResult,
            Model model, Principal principal, RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Stage stage = stageDeLEnseignant(idStage, enseignant);
        if (bindingResult.hasErrors()) {
            preparerFormObservation(model, enseignant, stage, false,
                    "/enseignant/stage/" + idStage + "/observations/nouvelle");
            return "enseignant/formObservation";
        }
        observationService.ajouter(idStage, enseignant.getId(), observation);
        ra.addFlashAttribute("message", "Observation ajoutee");
        return "redirect:/enseignant/stage/" + idStage;
    }

    @GetMapping("/observations/{idObservation}/modifier")
    public String formModifierObservation(@PathVariable Long idObservation, Model model,
            Principal principal) {
        Enseignant enseignant = enseignantConnecte(principal);
        Observation observation = observationService.findById(idObservation);
        Stage stage = stageDeLEnseignant(observation.getStage().getId(), enseignant);
        verifierAuteur(observation, enseignant);
        model.addAttribute("observation", observation);
        preparerFormObservation(model, enseignant, stage, true,
                "/enseignant/observations/" + idObservation + "/modifier");
        return "enseignant/formObservation";
    }

    @PostMapping("/observations/{idObservation}/modifier")
    public String modifierObservation(@PathVariable Long idObservation,
            @Valid @ModelAttribute("observation") Observation observation, BindingResult bindingResult,
            Model model, Principal principal, RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Observation existante = observationService.findById(idObservation);
        Stage stage = stageDeLEnseignant(existante.getStage().getId(), enseignant);
        verifierAuteur(existante, enseignant);
        if (bindingResult.hasErrors()) {
            preparerFormObservation(model, enseignant, stage, true,
                    "/enseignant/observations/" + idObservation + "/modifier");
            return "enseignant/formObservation";
        }
        try {
            observationService.modifier(idObservation, observation);
            ra.addFlashAttribute("message", "Observation modifiee");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/enseignant/stage/" + stage.getId();
    }

    @PostMapping("/observations/{idObservation}/supprimer")
    public String supprimerObservation(@PathVariable Long idObservation, Principal principal,
            RedirectAttributes ra) {
        Enseignant enseignant = enseignantConnecte(principal);
        Observation observation = observationService.findById(idObservation);
        Stage stage = stageDeLEnseignant(observation.getStage().getId(), enseignant);
        verifierAuteur(observation, enseignant);
        try {
            observationService.supprimer(idObservation);
            ra.addFlashAttribute("message", "Observation supprimee");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/enseignant/stage/" + stage.getId();
    }

    private void preparerFormObservation(Model model, Enseignant enseignant, Stage stage,
            boolean edition, String formAction) {
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("stage", stage);
        model.addAttribute("edition", edition);
        model.addAttribute("formAction", formAction);
    }

    /** Un enseignant ne modifie que les observations qu'il a lui-meme redigees. */
    private void verifierAuteur(Observation observation, Enseignant enseignant) {
        if (observation.getAuteur() == null || !observation.getAuteur().getId().equals(enseignant.getId()))
            throw new AccessDeniedException("Vous ne pouvez modifier que vos propres observations");
    }

    // ------------------------------------------------------------------
    // Controle d'acces du controleur
    // ------------------------------------------------------------------

    /**
     * Resout la personne connectee a partir du username du Principal.
     * La securite web garantit deja ROLE_ENSEIGNANT ; le controle du type
     * protege aussi les appels directs (tests, futurs controleurs).
     */
    private Enseignant enseignantConnecte(Principal principal) {
        Personne personne = personneRepos.findByUsername(principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable"));
        if (!(personne instanceof Enseignant enseignant))
            throw new AccessDeniedException("Espace reserve aux enseignants");
        return enseignant;
    }

    /**
     * Un enseignant n'accede qu'aux stages dont il est l'encadrant.
     * Sans ce controle, /enseignant/stage/42 ouvrirait le stage d'un collegue.
     */
    private Stage stageDeLEnseignant(Long idStage, Enseignant enseignant) {
        Stage stage = stageService.findById(idStage);
        if (stage.getEncadrant() == null || !stage.getEncadrant().getId().equals(enseignant.getId()))
            throw new AccessDeniedException("Ce stage ne vous est pas affecte");
        return stage;
    }
}
