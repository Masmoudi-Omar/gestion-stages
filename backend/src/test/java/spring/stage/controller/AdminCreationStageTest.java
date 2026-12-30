package spring.stage.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.StageRepository;

/**
 * Creation d'un stage par l'administrateur, du formulaire jusqu'a la base.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminCreationStageTest {

    @Autowired
    private MockMvc mvc;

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

    private Etudiant etudiant;
    private Etudiant desactive;
    private Entreprise entreprise;
    private Enseignant enseignant;

    @BeforeEach
    void creerJeuDeDonnees() {
        etudiant = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn",
                "sami", "hash", "M001", "GL"));
        desactive = new Etudiant("Ancien", "Compte", "ancien@test.tn", "ancien", "hash", "M002", "GL");
        desactive.setActived(false);
        etudiantRepos.save(desactive);
        entreprise = entrepriseRepos.save(new Entreprise("Alpha", "Rue 1", "Sfax",
                "Informatique", "a@test.tn"));
        enseignant = enseignantRepos.saveAndFlush(new Enseignant("Trabelsi", "Mona",
                "mona@test.tn", "mona", "hash", "Informatique"));
    }

    // Requete valide ; chaque test remplace ou ajoute ce qu'il verifie
    private MockHttpServletRequestBuilder requete(String sujet, String debut, String fin, Etudiant e) {
        return post("/admin/stages/save").with(user("admin").roles("ADMIN")).with(csrf())
                .param("sujet", sujet).param("dateDebut", debut).param("dateFin", fin)
                .param("anneeUniversitaire", "2026/2027")
                .param("idEtudiant", e.getId().toString())
                .param("idEntreprise", entreprise.getId().toString());
    }

    private MockHttpServletRequestBuilder requeteValide() {
        return requete("Portail RH", "2027-02-01", "2027-06-30", etudiant);
    }

    @Test
    void leFormulaireEstAccessibleEtNeProposeQueLesEtudiantsActifs() throws Exception {
        var admin = user("admin").roles("ADMIN");
        mvc.perform(get("/admin/affectation").with(admin))
                .andExpect(content().string(containsString("/admin/stages/form")));
        mvc.perform(get("/admin/stages/form").with(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/formStage"))
                .andExpect(content().string(containsString("Ben Ali Sami (M001)")))
                .andExpect(content().string(containsString("Alpha")))
                .andExpect(content().string(not(containsString("M002"))));
    }

    @Test
    void creerUnStageGenereSesEtapesPuisPermetLAffectation() throws Exception {
        mvc.perform(requeteValide())
                .andExpect(redirectedUrl("/admin/affectation"))
                .andExpect(flash().attributeExists("message"));

        List<Stage> stages = stageRepos.findByEtudiantOrderByDateDebutDesc(etudiant);
        assertEquals(1, stages.size());
        Stage cree = stages.get(0);
        assertEquals("Portail RH", cree.getSujet());
        assertEquals("2026/2027", cree.getAnneeUniversitaire());
        assertEquals(StatutStage.EN_ATTENTE, cree.getStatut());
        assertEquals(entreprise.getId(), cree.getEntreprise().getId());
        assertNull(cree.getEncadrant());
        List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(cree);
        assertEquals(5, etapes.size());
        assertTrue(etapes.stream().allMatch(e -> e.getStatut() == StatutEtape.EN_ATTENTE));

        mvc.perform(post("/admin/affectation/affecter").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("idStage", cree.getId().toString())
                        .param("idEnseignant", enseignant.getId().toString()))
                .andExpect(flash().attributeExists("message"));
        assertEquals(1, stageRepos.findByEncadrant(enseignant).size());
    }

    @Test
    void lAnneeUniversitaireEstFacultative() throws Exception {
        mvc.perform(post("/admin/stages/save").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("sujet", "Portail RH").param("anneeUniversitaire", "")
                        .param("dateDebut", "2027-02-01").param("dateFin", "2027-06-30")
                        .param("idEtudiant", etudiant.getId().toString())
                        .param("idEntreprise", entreprise.getId().toString()))
                .andExpect(redirectedUrl("/admin/affectation"));
        assertNull(stageRepos.findByEtudiantOrderByDateDebutDesc(etudiant).get(0).getAnneeUniversitaire());
    }

    @Test
    void unFormulaireVideAfficheUnMessageParChamp() throws Exception {
        mvc.perform(post("/admin/stages/save").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("sujet", "   ").param("dateDebut", "").param("dateFin", "")
                        .param("anneeUniversitaire", "2026").param("idEtudiant", "").param("idEntreprise", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/formStage"))
                .andExpect(model().attributeHasFieldErrors("stage", "sujet", "dateDebut",
                        "dateFin", "anneeUniversitaire"))
                .andExpect(content().string(containsString("Le sujet est obligatoire")))
                .andExpect(content().string(containsString("La date de debut est obligatoire")))
                .andExpect(content().string(containsString("Format attendu : 2026/2027")))
                .andExpect(content().string(containsString("Veuillez choisir un etudiant")))
                .andExpect(content().string(containsString("Veuillez choisir une entreprise")));
        assertEquals(0, stageRepos.count());
    }

    @Test
    void desDatesInverseesSontRefuseesSansPerdreLaSaisie() throws Exception {
        mvc.perform(requete("Portail RH", "2027-06-30", "2027-02-01", etudiant))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/formStage"))
                .andExpect(content().string(containsString("La date de fin doit etre apres la date de debut")))
                .andExpect(content().string(containsString("value=\"Portail RH\"")))
                .andExpect(content().string(containsString("value=\"2027-06-30\"")))
                .andExpect(content().string(containsString(
                        "selected=\"selected\">Ben Ali Sami (M001)")));
        assertEquals(0, stageRepos.count());
    }

    @Test
    void uneDateIllisibleEstRefusee() throws Exception {
        mvc.perform(requete("Portail RH", "31/12/2027", "2027-06-30", etudiant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La date de debut est invalide")));
    }

    @Test
    void unEtudiantDesactiveEstRefuse() throws Exception {
        mvc.perform(requete("Portail RH", "2027-02-01", "2027-06-30", desactive))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Veuillez choisir un etudiant")));
        assertEquals(0, stageRepos.count());
    }

    @Test
    void lesChampsNonPrevusSontIgnores() throws Exception {
        mvc.perform(requeteValide().param("id", "999").param("statut", "TERMINE")
                        .param("encadrant.id", enseignant.getId().toString())
                        .param("etudiant.nom", "Pirate"))
                .andExpect(redirectedUrl("/admin/affectation"));
        Stage cree = stageRepos.findByEtudiantOrderByDateDebutDesc(etudiant).get(0);
        assertEquals(StatutStage.EN_ATTENTE, cree.getStatut());
        assertNull(cree.getEncadrant());
        assertEquals("Ben Ali", cree.getEtudiant().getNom());
    }

    @Test
    void laCreationEstReserveeALAdministrateurAvecJetonCsrf() throws Exception {
        mvc.perform(get("/admin/stages/form").with(user("mona").roles("ENSEIGNANT")))
                .andExpect(status().isForbidden());
        mvc.perform(requeteValide().with(user("mona").roles("ENSEIGNANT")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/stages/save").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
        assertEquals(0, stageRepos.count());
    }
}
