package spring.stage.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.GregorianCalendar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.PersonneRepository;
import spring.stage.repository.StageRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    private Enseignant enseignant;
    private Entreprise entreprise;
    private Stage stage;

    @BeforeEach
    void creerJeuDeDonnees() {
        for (int i = 1; i <= 8; i++) {
            etudiantRepos.save(new Etudiant("Nom" + i, "Prenom" + i,
                    "etud" + i + "@test.tn", "etud" + i, "hash", "M00" + i, "GL"));
        }
        enseignant = enseignantRepos.save(new Enseignant("Trabelsi", "Mona",
                "mona@test.tn", "mona", "hash", "Informatique"));
        entreprise = entrepriseRepos.save(new Entreprise("Alpha", "Rue 1", "Sfax",
                "Informatique", "a@test.tn"));
        Etudiant etudiant = etudiantRepos.findByMatricule("M001").orElseThrow();
        stage = new Stage("Stage de fin d'etudes",
                new GregorianCalendar(2026, 1, 1).getTime(),
                new GregorianCalendar(2026, 5, 30).getTime(), "2025/2026", etudiant);
        stage.setEntreprise(entreprise);
        stage.setStatut(StatutStage.EN_COURS);
        stageRepos.saveAndFlush(stage);
        Etape etape = new Etape("Rapport", 1, null, stage);
        etape.setStatut(StatutEtape.VALIDEE);
        etapeRepos.saveAndFlush(etape);
    }

    @Test
    void toutesLesPagesAdminSeRendentAvecLeLayout() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(get("/admin").with(admin)).andExpect(redirectedUrl("/admin/etudiants"));

        mvc.perform(get("/admin/etudiants").with(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/etudiants"))
                .andExpect(content().string(containsString("Gestion des stages")))
                .andExpect(content().string(containsString("Deconnexion")))
                .andExpect(content().string(containsString("Affectation")));

        mvc.perform(get("/admin/etudiants/form").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEtudiant"));
        mvc.perform(get("/admin/etudiants/edit").param("id", etudiantRepos.findByMatricule("M001").orElseThrow().getId().toString()).with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEtudiant"));

        mvc.perform(get("/admin/enseignants").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/enseignants"));
        mvc.perform(get("/admin/enseignants/form").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEnseignant"));
        mvc.perform(get("/admin/enseignants/edit").param("id", enseignant.getId().toString()).with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEnseignant"));

        mvc.perform(get("/admin/entreprises").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/entreprises"));
        mvc.perform(get("/admin/entreprises/form").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEntreprise"));
        mvc.perform(get("/admin/entreprises/edit").param("id", entreprise.getId().toString()).with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/formEntreprise"));

        mvc.perform(get("/admin/affectation").with(admin))
                .andExpect(status().isOk()).andExpect(view().name("admin/affectation"));

        mvc.perform(get("/statistiques").with(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("statistiques/tableauDeBord"))
                .andExpect(model().attributeExists("totalStages", "parStatut", "parEntreprise",
                        "parEncadrant", "progressionMoyenne"));
    }

    @Test
    void pageLoginAccessibleSansAuthentification() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Se connecter")));
    }

    @Test
    void listeEtudiantsEstPagineeEtFiltree() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(get("/admin/etudiants").param("page", "0").param("motCle", "Nom").with(admin))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pageCourante", 0))
                .andExpect(model().attribute("motCle", "Nom"))
                .andExpect(content().string(containsString("Suivant")));

        mvc.perform(get("/admin/etudiants").param("page", "1").param("motCle", "Nom").with(admin))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pageCourante", 1))
                .andExpect(content().string(containsString("Precedent")));

        mvc.perform(get("/admin/etudiants").param("motCle", "AucunResultat").with(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun etudiant trouve")));
    }

    @Test
    void creerUnEtudiantPuisRefuserUnDoublon() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(post("/admin/etudiants/save").with(admin).with(csrf())
                        .param("nom", "Gharbi").param("prenom", "Nour")
                        .param("email", "nour@test.tn").param("username", "nour")
                        .param("password", "secret").param("matricule", "M999")
                        .param("filiere", "GL"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/etudiants?page=0&motCle="))
                .andExpect(flash().attributeExists("message"));

        Personne cree = personneRepos.findByUsername("nour").orElseThrow();
        assertTrue(cree instanceof Etudiant);
        assertEquals("M999", ((Etudiant) cree).getMatricule());

        mvc.perform(post("/admin/etudiants/save").with(admin).with(csrf())
                        .param("nom", "Gharbi").param("prenom", "Nour")
                        .param("email", "nour@test.tn").param("username", "nour")
                        .param("password", "secret").param("matricule", "M998")
                        .param("filiere", "GL"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/formEtudiant"))
                .andExpect(content().string(containsString("deja pris")));
    }

    @Test
    void validationDuFormulaireEtudiantRendLesErreurs() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(post("/admin/etudiants/save").with(admin).with(csrf())
                        .param("nom", "A").param("prenom", "B")
                        .param("email", "pas-un-email").param("username", "ab")
                        .param("password", "").param("matricule", "M")
                        .param("filiere", "G"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/formEtudiant"))
                .andExpect(model().attributeHasFieldErrors("etudiant", "nom", "email",
                        "username", "password", "matricule", "filiere"));
    }

    @Test
    void gererLesEntreprisesParLeControleur() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(post("/admin/entreprises/save").with(admin).with(csrf())
                        .param("raisonSociale", "Beta").param("ville", "Tunis")
                        .param("secteur", "Services").param("contact", "b@test.tn")
                        .param("adresse", "Rue 2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("message"));
        assertTrue(entrepriseRepos.findByRaisonSocialeLikeIgnoreCase("%Beta%",
                org.springframework.data.domain.PageRequest.of(0, 1)).getTotalElements() > 0);

        // Alpha est referencee par un stage : suppression refusee, message d'erreur
        mvc.perform(post("/admin/entreprises/delete").with(admin).with(csrf())
                        .param("id", entreprise.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erreur"));
        assertTrue(entrepriseRepos.findById(entreprise.getId()).isPresent());
    }

    @Test
    void affecterUnEnseignantDepuisLAdministration() throws Exception {
        var admin = user("admin").roles("ADMIN");

        mvc.perform(post("/admin/affectation/affecter").with(admin).with(csrf())
                        .param("idStage", stage.getId().toString())
                        .param("idEnseignant", enseignant.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/affectation"))
                .andExpect(flash().attributeExists("message"));

        assertEquals(enseignant.getId(),
                stageRepos.findById(stage.getId()).orElseThrow().getEncadrant().getId());
    }

    @Test
    void unEnseignantNAccedePasAuxPagesAdmin() throws Exception {
        mvc.perform(get("/admin/etudiants").with(user("mona").roles("ENSEIGNANT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/statistiques").with(user("mona").roles("ENSEIGNANT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void pageErreur404SeRend() throws Exception {
        var admin = user("admin").roles("ADMIN");
        mvc.perform(get("/error").with(admin)
                        .accept(org.springframework.http.MediaType.TEXT_HTML)
                        .requestAttr("jakarta.servlet.error.status_code", 404))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Page introuvable")));
    }

    @Test
    void modifierUnEtudiantConserveSonMotDePasseSiVide() throws Exception {
        Etudiant etudiant = etudiantRepos.findByMatricule("M001").orElseThrow();
        String ancienHash = etudiant.getPassword();
        var admin = user("admin").roles("ADMIN");

        mvc.perform(post("/admin/etudiants/update").with(admin).with(csrf())
                        .param("id", etudiant.getId().toString())
                        .param("nom", "NouveauNom").param("prenom", "Prenom1")
                        .param("email", "etud1@test.tn").param("username", "etud1")
                        .param("password", "").param("matricule", "M001")
                        .param("filiere", "RT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("message"));

        Etudiant modifie = etudiantRepos.findByMatricule("M001").orElseThrow();
        assertEquals("NouveauNom", modifie.getNom());
        assertEquals("RT", modifie.getFiliere());
        assertEquals(ancienHash, modifie.getPassword());
        assertFalse(modifie.getNom().equals("Nom1"));
    }
}
