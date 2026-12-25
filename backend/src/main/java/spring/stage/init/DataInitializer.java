package spring.stage.init;

import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import spring.stage.model.Administrateur;
import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Livrable;
import spring.stage.model.Observation;
import spring.stage.model.Personne;
import spring.stage.model.Reunion;
import spring.stage.model.Stage;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.PersonneRepository;
import spring.stage.service.IEtapeService;
import spring.stage.service.ILivrableService;
import spring.stage.service.IObservationService;
import spring.stage.service.IReunionService;
import spring.stage.service.IStageService;
import spring.stage.service.IUtilisateurService;

/**
 * Jeu de donnees de demonstration, execute au demarrage de l'application.
 *
 * Comptes : 1 administrateur, 2 enseignants, 5 etudiants.
 * Entreprises : 3. Stages : 7, dont des historiques TERMINE et des stages
 * en cours a differents avancements, pour que chaque ecran ait de quoi
 * montrer (progression, etapes a valider, reunions, observations...).
 *
 * Les services portent @Secured : le role attendu change selon l'operation
 * (creation de compte et de stage par l'administrateur, soumission d'etape
 * par l'etudiant, validation par l'enseignant). On installe donc une
 * authentification temporaire dans le SecurityContext avant chaque appel,
 * comme le recommande docs/SECURITE.md.
 *
 * app.init-data=false desactive l'initialisation (c'est le cas dans les
 * tests, pour ne pas melanger ces donnees avec celles des fixtures).
 */
@Component
@ConditionalOnProperty(name = "app.init-data", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    // Mots de passe en clair : ils sont haches en BCrypt par IUtilisateurService.
    private static final String MOT_DE_PASSE_ADMIN = "admin123";
    private static final String MOT_DE_PASSE_ENSEIGNANT = "prof123";
    private static final String MOT_DE_PASSE_ETUDIANT = "etud123";

    @Autowired
    private IUtilisateurService utilisateurService;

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

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Override
    public void run(String... args) {
        // Avec ddl-auto=update (ou une base deja remplie), ne pas dupliquer
        // les comptes : les username et matricule sont uniques.
        if (personneRepos.count() > 0) {
            logger.info("Donnees de demonstration deja presentes : initialisation ignoree");
            return;
        }

        // ------------------------------------------------------------------
        // Comptes
        // ------------------------------------------------------------------
        creerCompte(new Administrateur("Gestionnaire", "Amine", "admin@stage.tn",
                "admin", MOT_DE_PASSE_ADMIN));

        Enseignant mona = (Enseignant) creerCompte(new Enseignant("Trabelsi", "Mona",
                "mona.trabelsi@stage.tn", "mona", MOT_DE_PASSE_ENSEIGNANT, "Informatique"));
        Enseignant hedi = (Enseignant) creerCompte(new Enseignant("Ayari", "Hedi",
                "hedi.ayari@stage.tn", "hedi", MOT_DE_PASSE_ENSEIGNANT, "Reseaux et telecoms"));

        Etudiant sami = (Etudiant) creerCompte(new Etudiant("Ben Ali", "Sami",
                "sami.benali@stage.tn", "sami", MOT_DE_PASSE_ETUDIANT, "M001", "Genie logiciel"));
        Etudiant lina = (Etudiant) creerCompte(new Etudiant("Gharbi", "Lina",
                "lina.gharbi@stage.tn", "lina", MOT_DE_PASSE_ETUDIANT, "M002", "Reseaux et telecoms"));
        Etudiant karim = (Etudiant) creerCompte(new Etudiant("Bouazizi", "Karim",
                "karim.bouazizi@stage.tn", "karim", MOT_DE_PASSE_ETUDIANT, "M003", "Genie logiciel"));
        Etudiant nour = (Etudiant) creerCompte(new Etudiant("Mejri", "Nour",
                "nour.mejri@stage.tn", "nour", MOT_DE_PASSE_ETUDIANT, "M004", "Informatique"));
        Etudiant ines = (Etudiant) creerCompte(new Etudiant("Khelifi", "Ines",
                "ines.khelifi@stage.tn", "ines", MOT_DE_PASSE_ETUDIANT, "M005", "Reseaux et telecoms"));

        // ------------------------------------------------------------------
        // Entreprises
        // IEntrepriseService appartient a C et n'est pas encore livre :
        // on passe par le repository (aucune regle metier a ce niveau).
        // ------------------------------------------------------------------
        Entreprise acme = entrepriseRepos.save(new Entreprise("ACME Digital",
                "12 rue de la Liberte", "Tunis", "Informatique", "contact@acme-digital.tn"));
        Entreprise technoSoft = entrepriseRepos.save(new Entreprise("TechnoSoft",
                "5 avenue Habib Bourguiba", "Sfax", "Developpement logiciel", "contact@technosoft.tn"));
        Entreprise mediNet = entrepriseRepos.save(new Entreprise("MediNet",
                "8 rue du Lac", "Sousse", "Reseaux et telecoms", "contact@medinet.tn"));

        // ------------------------------------------------------------------
        // Stages
        // Regle : un seul stage EN_COURS par etudiant. On termine donc les
        // historiques avant de creer le stage courant du meme etudiant.
        // ------------------------------------------------------------------

        // Sami : un stage historique TERMINE (100 %), puis un stage courant
        // EN_COURS avec 2 etapes validees et la 3e soumise (40 %).
        Stage historiqueSami = creerStage("Developpement d'une application web de gestion de stock",
                date(2025, 9, 15), date(2026, 6, 30), "2025/2026", sami, acme, mona);
        validerEtapes(historiqueSami, 5, false);

        Stage courantSami = creerStage("Refonte du portail intranet",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", sami, technoSoft, mona);
        validerEtapes(courantSami, 2, true);

        // Lina : stage courant EN_COURS, 1 etape validee, la 2e soumise (20 %).
        Stage courantLina = creerStage("Application mobile de suivi des livraisons",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", lina, mediNet, mona);
        validerEtapes(courantLina, 1, true);

        // Karim : stage courant EN_COURS, 1 etape validee, la 2e soumise (20 %).
        Stage courantKarim = creerStage("Migration de la base de donnees vers le cloud",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", karim, acme, hedi);
        validerEtapes(courantKarim, 1, true);

        // Nour : stage courant tout juste cree, EN_ATTENTE (0 %).
        creerStage("Mise en place d'une solution de supervision reseau",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", nour, mediNet, hedi);

        // Ines : un stage historique TERMINE (100 %) et un stage courant
        // encore EN_ATTENTE (0 %).
        Stage historiqueInes = creerStage("Site vitrine pour une association culturelle",
                date(2025, 9, 15), date(2026, 6, 30), "2025/2026", ines, technoSoft, hedi);
        validerEtapes(historiqueInes, 5, false);

        creerStage("Audit de securite d'une application web",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", ines, acme, hedi);

        // ------------------------------------------------------------------
        // Suivi de demonstration sur le stage courant de Sami
        // ------------------------------------------------------------------
        executerAvecRole("ROLE_ENSEIGNANT", () -> reunionService.ajouter(courantSami.getId(),
                new Reunion(date(2026, 11, 10), "presentiel",
                        "Point sur l'analyse des besoins et le planning de realisation.", null)));
        executerAvecRole("ROLE_ENSEIGNANT", () -> reunionService.ajouter(courantSami.getId(),
                new Reunion(date(2026, 12, 8), "visioconference",
                        "Revue de la maquette et des premiers ecrans.", null)));

        executerAvecRole("ROLE_ENSEIGNANT", () -> observationService.ajouter(courantSami.getId(),
                mona.getId(), new Observation(
                        "Bon travail sur le cadrage. Poursuivre avec la maquette des ecrans principaux.",
                        "recommandation", null, null)));

        executerAvecRole("ROLE_ETUDIANT", () -> livrableService.ajouter(courantSami.getId(),
                new Livrable("Cahier des charges",
                        "Premiere version du cahier des charges fonctionnel",
                        "https://exemple.tn/cahier-des-charges", null)));

        logger.info("Donnees de demonstration injectees : 1 admin, 2 enseignants, 5 etudiants, "
                + "3 entreprises, 7 stages");
    }

    /** Cree un compte : IUtilisateurService.creer exige ROLE_ADMIN. */
    private Personne creerCompte(Personne personne) {
        return avecRole("ROLE_ADMIN", () -> utilisateurService.creer(personne));
    }

    /** Cree un stage et ses cinq etapes par defaut (IStageService.creer exige ROLE_ADMIN). */
    private Stage creerStage(String sujet, Date debut, Date fin, String annee,
            Etudiant etudiant, Entreprise entreprise, Enseignant encadrant) {
        Stage stage = new Stage(sujet, debut, fin, annee, etudiant);
        stage.setEntreprise(entreprise);
        stage.setEncadrant(encadrant);
        return avecRole("ROLE_ADMIN", () -> stageService.creer(stage));
    }

    /**
     * Fait avancer les etapes d'un stage : chaque etape validee est d'abord
     * soumise par l'etudiant puis validee par l'enseignant. Avec soumettreSuivante,
     * l'etape suivante est en plus laissee SOUMISE pour l'ecran de validation.
     */
    private void validerEtapes(Stage stage, int nbValidees, boolean soumettreSuivante) {
        List<Etape> etapes = avecRole("ROLE_ADMIN", () -> etapeService.findByStage(stage.getId()));
        for (int i = 0; i < nbValidees; i++) {
            final Long idEtape = etapes.get(i).getId();
            executerAvecRole("ROLE_ETUDIANT", () -> etapeService.soumettre(idEtape));
            executerAvecRole("ROLE_ENSEIGNANT", () -> etapeService.valider(idEtape));
        }
        if (soumettreSuivante && nbValidees < etapes.size()) {
            final Long idSuivante = etapes.get(nbValidees).getId();
            executerAvecRole("ROLE_ETUDIANT", () -> etapeService.soumettre(idSuivante));
        }
    }

    /** Execute un appel de service avec l'authentification technique "init". */
    private <T> T avecRole(String role, Supplier<T> action) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("init", null,
                        AuthorityUtils.createAuthorityList(role)));
        try {
            return action.get();
        } finally {
            // Ne jamais laisser le contexte de securite "init" apres l'initialisation.
            SecurityContextHolder.clearContext();
        }
    }

    private void executerAvecRole(String role, Runnable action) {
        avecRole(role, () -> {
            action.run();
            return null;
        });
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }
}
