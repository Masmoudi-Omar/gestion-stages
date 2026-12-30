package spring.stage.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Stage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.service.IAffectationService;
import spring.stage.service.IEntrepriseService;
import spring.stage.service.IStageService;
import spring.stage.service.IUtilisateurService;

/**
 * Espace administrateur pedagogique (SSR Thymeleaf).
 * Gere les etudiants, les enseignants, les entreprises d'accueil, la creation
 * des stages et l'affectation d'un encadrant aux stages.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int TAILLE_PAGE = 6;

    @Autowired
    private IUtilisateurService utilisateurService;

    @Autowired
    private IEntrepriseService entrepriseService;

    @Autowired
    private IAffectationService affectationService;

    @Autowired
    private IStageService stageService;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    // Page d'accueil apres login : la liste des etudiants
    @GetMapping({ "", "/" })
    public String accueil() {
        return "redirect:/admin/etudiants";
    }

    // ------------------------------------------------------------------ Etudiants

    @GetMapping("/etudiants")
    public String etudiants(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, Model model) {
        String mc = motCle == null ? "" : motCle.trim();
        Page<Etudiant> pageEtudiants = etudiantRepos.findByNomLikeIgnoreCase("%" + mc + "%",
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("nom").ascending()));
        model.addAttribute("pageEtudiants", pageEtudiants);
        model.addAttribute("pageCourante", pageEtudiants.getNumber());
        model.addAttribute("motCle", mc);
        return "admin/etudiants";
    }

    @GetMapping("/etudiants/form")
    public String formEtudiant(Model model) {
        model.addAttribute("etudiant", new Etudiant());
        model.addAttribute("creation", true);
        return "admin/formEtudiant";
    }

    @GetMapping("/etudiants/edit")
    public String editEtudiant(@RequestParam(defaultValue = "0") Long id, Model model) {
        Personne personne = trouverOu404(() -> utilisateurService.findById(id));
        if (!(personne instanceof Etudiant etudiant))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Etudiant introuvable");
        // Ne jamais renvoyer le hash du mot de passe dans le formulaire
        etudiant.setPassword("");
        model.addAttribute("etudiant", etudiant);
        model.addAttribute("creation", false);
        return "admin/formEtudiant";
    }

    @PostMapping("/etudiants/save")
    public String saveEtudiant(@Valid @ModelAttribute("etudiant") Etudiant etudiant,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (etudiant.getPassword() == null || etudiant.getPassword().isBlank())
            result.rejectValue("password", "error.password", "Le mot de passe est obligatoire");
        if (result.hasErrors()) {
            model.addAttribute("creation", true);
            return "admin/formEtudiant";
        }
        try {
            etudiant.setId(null);
            utilisateurService.creer(etudiant);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", true);
            return "admin/formEtudiant";
        }
        ra.addFlashAttribute("message", "Etudiant ajoute avec succes");
        return redirigerVers("/admin/etudiants", page, motCle);
    }

    @PostMapping("/etudiants/update")
    public String updateEtudiant(@Valid @ModelAttribute("etudiant") Etudiant etudiant,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (etudiant.getId() == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Etudiant introuvable");
        if (result.hasErrors()) {
            model.addAttribute("creation", false);
            return "admin/formEtudiant";
        }
        try {
            utilisateurService.modifier(etudiant);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", false);
            return "admin/formEtudiant";
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        ra.addFlashAttribute("message", "Etudiant modifie avec succes");
        return redirigerVers("/admin/etudiants", page, motCle);
    }

    @PostMapping("/etudiants/desactiver")
    public String desactiverEtudiant(@RequestParam(defaultValue = "0") Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, RedirectAttributes ra) {
        trouverOu404(() -> {
            utilisateurService.desactiver(id);
            return null;
        });
        ra.addFlashAttribute("message", "Etudiant desactive");
        return redirigerVers("/admin/etudiants", page, motCle);
    }

    @PostMapping("/etudiants/activer")
    public String activerEtudiant(@RequestParam(defaultValue = "0") Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, RedirectAttributes ra) {
        trouverOu404(() -> {
            utilisateurService.activer(id);
            return null;
        });
        ra.addFlashAttribute("message", "Etudiant active");
        return redirigerVers("/admin/etudiants", page, motCle);
    }

    // ------------------------------------------------------------------ Enseignants

    @GetMapping("/enseignants")
    public String enseignants(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, Model model) {
        String mc = motCle == null ? "" : motCle.trim();
        Page<Enseignant> pageEnseignants = enseignantRepos.findByNomLikeIgnoreCase("%" + mc + "%",
                PageRequest.of(Math.max(page, 0), TAILLE_PAGE, Sort.by("nom").ascending()));
        model.addAttribute("pageEnseignants", pageEnseignants);
        model.addAttribute("pageCourante", pageEnseignants.getNumber());
        model.addAttribute("motCle", mc);
        return "admin/enseignants";
    }

    @GetMapping("/enseignants/form")
    public String formEnseignant(Model model) {
        model.addAttribute("enseignant", new Enseignant());
        model.addAttribute("creation", true);
        return "admin/formEnseignant";
    }

    @GetMapping("/enseignants/edit")
    public String editEnseignant(@RequestParam(defaultValue = "0") Long id, Model model) {
        Personne personne = trouverOu404(() -> utilisateurService.findById(id));
        if (!(personne instanceof Enseignant enseignant))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enseignant introuvable");
        enseignant.setPassword("");
        model.addAttribute("enseignant", enseignant);
        model.addAttribute("creation", false);
        return "admin/formEnseignant";
    }

    @PostMapping("/enseignants/save")
    public String saveEnseignant(@Valid @ModelAttribute("enseignant") Enseignant enseignant,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (enseignant.getPassword() == null || enseignant.getPassword().isBlank())
            result.rejectValue("password", "error.password", "Le mot de passe est obligatoire");
        if (result.hasErrors()) {
            model.addAttribute("creation", true);
            return "admin/formEnseignant";
        }
        try {
            enseignant.setId(null);
            utilisateurService.creer(enseignant);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", true);
            return "admin/formEnseignant";
        }
        ra.addFlashAttribute("message", "Enseignant ajoute avec succes");
        return redirigerVers("/admin/enseignants", page, motCle);
    }

    @PostMapping("/enseignants/update")
    public String updateEnseignant(@Valid @ModelAttribute("enseignant") Enseignant enseignant,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (enseignant.getId() == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enseignant introuvable");
        if (result.hasErrors()) {
            model.addAttribute("creation", false);
            return "admin/formEnseignant";
        }
        try {
            utilisateurService.modifier(enseignant);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", false);
            return "admin/formEnseignant";
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        ra.addFlashAttribute("message", "Enseignant modifie avec succes");
        return redirigerVers("/admin/enseignants", page, motCle);
    }

    @PostMapping("/enseignants/desactiver")
    public String desactiverEnseignant(@RequestParam(defaultValue = "0") Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, RedirectAttributes ra) {
        trouverOu404(() -> {
            utilisateurService.desactiver(id);
            return null;
        });
        ra.addFlashAttribute("message", "Enseignant desactive");
        return redirigerVers("/admin/enseignants", page, motCle);
    }

    @PostMapping("/enseignants/activer")
    public String activerEnseignant(@RequestParam(defaultValue = "0") Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, RedirectAttributes ra) {
        trouverOu404(() -> {
            utilisateurService.activer(id);
            return null;
        });
        ra.addFlashAttribute("message", "Enseignant active");
        return redirigerVers("/admin/enseignants", page, motCle);
    }

    // ------------------------------------------------------------------ Entreprises

    @GetMapping("/entreprises")
    public String entreprises(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, Model model) {
        String mc = motCle == null ? "" : motCle.trim();
        Page<Entreprise> pageEntreprises = entrepriseService.rechercher(mc, page, TAILLE_PAGE);
        model.addAttribute("pageEntreprises", pageEntreprises);
        model.addAttribute("pageCourante", pageEntreprises.getNumber());
        model.addAttribute("motCle", mc);
        return "admin/entreprises";
    }

    @GetMapping("/entreprises/form")
    public String formEntreprise(Model model) {
        model.addAttribute("entreprise", new Entreprise());
        model.addAttribute("creation", true);
        return "admin/formEntreprise";
    }

    @GetMapping("/entreprises/edit")
    public String editEntreprise(@RequestParam(defaultValue = "0") Long id, Model model) {
        Entreprise entreprise = trouverOu404(() -> entrepriseService.findById(id));
        model.addAttribute("entreprise", entreprise);
        model.addAttribute("creation", false);
        return "admin/formEntreprise";
    }

    @PostMapping("/entreprises/save")
    public String saveEntreprise(@Valid @ModelAttribute("entreprise") Entreprise entreprise,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (result.hasErrors()) {
            model.addAttribute("creation", true);
            return "admin/formEntreprise";
        }
        try {
            entreprise.setId(null);
            entrepriseService.creer(entreprise);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", true);
            return "admin/formEntreprise";
        }
        ra.addFlashAttribute("message", "Entreprise ajoutee avec succes");
        return redirigerVers("/admin/entreprises", page, motCle);
    }

    @PostMapping("/entreprises/update")
    public String updateEntreprise(@Valid @ModelAttribute("entreprise") Entreprise entreprise,
            BindingResult result, Model model, RedirectAttributes ra,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle) {
        if (entreprise.getId() == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Entreprise introuvable");
        if (result.hasErrors()) {
            model.addAttribute("creation", false);
            return "admin/formEntreprise";
        }
        try {
            entrepriseService.modifier(entreprise);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            model.addAttribute("creation", false);
            return "admin/formEntreprise";
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        ra.addFlashAttribute("message", "Entreprise modifiee avec succes");
        return redirigerVers("/admin/entreprises", page, motCle);
    }

    @PostMapping("/entreprises/delete")
    public String deleteEntreprise(@RequestParam(defaultValue = "0") Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String motCle, RedirectAttributes ra) {
        try {
            entrepriseService.supprimer(id);
            ra.addFlashAttribute("message", "Entreprise supprimee");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        return redirigerVers("/admin/entreprises", page, motCle);
    }

    // ------------------------------------------------------------------ Stages

    /**
     * Seuls ces champs du stage viennent du formulaire : le statut, l'encadrant et
     * le suivi ne peuvent pas etre imposes par la requete.
     * Une annee universitaire laissee vide devient null (champ facultatif).
     */
    @InitBinder("stage")
    public void champsDuStage(WebDataBinder binder) {
        binder.setAllowedFields("sujet", "dateDebut", "dateFin", "anneeUniversitaire");
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping("/stages/form")
    public String formStage(Model model) {
        model.addAttribute("stage", new Stage());
        return afficherFormStage(model, null, null);
    }

    @PostMapping("/stages/save")
    public String saveStage(@Valid @ModelAttribute("stage") Stage stage, BindingResult result,
            @RequestParam(required = false) Long idEtudiant,
            @RequestParam(required = false) Long idEntreprise,
            Model model, RedirectAttributes ra) {
        Etudiant etudiant = etudiantsActifs().stream()
                .filter(e -> e.getId().equals(idEtudiant)).findFirst().orElse(null);
        if (etudiant == null)
            result.reject("global", "Veuillez choisir un etudiant");
        Entreprise entreprise = entrepriseService.findAll().stream()
                .filter(e -> e.getId().equals(idEntreprise)).findFirst().orElse(null);
        if (entreprise == null)
            result.reject("global", "Veuillez choisir une entreprise");
        if (result.hasErrors())
            return afficherFormStage(model, idEtudiant, idEntreprise);

        stage.setEtudiant(etudiant);
        stage.setEntreprise(entreprise);
        try {
            stageService.creer(stage);
        } catch (IllegalArgumentException e) {
            result.reject("global", e.getMessage());
            return afficherFormStage(model, idEtudiant, idEntreprise);
        }
        ra.addFlashAttribute("message", "Stage \"" + stage.getSujet()
                + "\" cree avec succes. Vous pouvez maintenant lui affecter un encadrant.");
        return "redirect:/admin/affectation";
    }

    private String afficherFormStage(Model model, Long idEtudiant, Long idEntreprise) {
        model.addAttribute("etudiants", etudiantsActifs());
        model.addAttribute("entreprises", entrepriseService.findAll());
        model.addAttribute("idEtudiant", idEtudiant);
        model.addAttribute("idEntreprise", idEntreprise);
        return "admin/formStage";
    }

    // Un compte desactive ne recoit pas de nouveau stage
    private List<Etudiant> etudiantsActifs() {
        return etudiantRepos.findAll(Sort.by("nom", "prenom")).stream()
                .filter(Etudiant::isActived).toList();
    }

    // ------------------------------------------------------------------ Affectation

    @GetMapping("/affectation")
    public String affectation(Model model) {
        model.addAttribute("stagesNonAffectes", affectationService.findNonAffectes());
        model.addAttribute("stages", affectationService.findAll());
        model.addAttribute("enseignants", utilisateurService.findByRole("ROLE_ENSEIGNANT"));
        return "admin/affectation";
    }

    @PostMapping("/affectation/affecter")
    public String affecter(@RequestParam(defaultValue = "0") Long idStage,
            @RequestParam(defaultValue = "0") Long idEnseignant, RedirectAttributes ra) {
        try {
            Stage stage = affectationService.affecter(idStage, idEnseignant);
            ra.addFlashAttribute("message",
                    "Enseignant affecte au stage \"" + stage.getSujet() + "\"");
        } catch (IllegalArgumentException | NoSuchElementException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/affectation";
    }

    // ------------------------------------------------------------------ Outils

    private <T> T trouverOu404(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
    }

    private String redirigerVers(String chemin, int page, String motCle) {
        int pageSure = Math.max(page, 0);
        String mc = motCle == null ? "" : motCle;
        return "redirect:" + chemin + "?page=" + pageSure + "&motCle="
                + URLEncoder.encode(mc, StandardCharsets.UTF_8);
    }
}
