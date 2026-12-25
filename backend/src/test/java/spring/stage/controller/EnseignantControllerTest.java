package spring.stage.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Livrable;
import spring.stage.model.Observation;
import spring.stage.model.Reunion;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.LivrableRepository;
import spring.stage.repository.ObservationRepository;
import spring.stage.repository.ReunionRepository;
import spring.stage.repository.StageRepository;
import spring.stage.service.IEtapeService;
import spring.stage.service.IObservationService;
import spring.stage.service.IReunionService;
import spring.stage.service.IStageService;

/**
 * Tests MockMvc de l'espace enseignant (controleur + templates Thymeleaf).
 *
 * Le role et le compte par defaut sont ceux de Mona, enseignante connectee.
 * Les tests de cloisonnement surchargent l'utilisateur de la requete avec
 * .with(user("hedi").roles("ENSEIGNANT")).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "mona", roles = "ENSEIGNANT")
class EnseignantControllerTest {

    /**
     * Utilisateur des requetes MockMvc. @WithMockUser ne couvre que les appels
     * de service du @BeforeEach ; chaque requete HTTP porte explicitement son
     * authentification (SecurityMockMvcRequestPostProcessors).
     */
    private static final RequestPostProcessor MONA = user("mona").roles("ENSEIGNANT");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IStageService stageService;

    @Autowired
    private IEtapeService etapeService;

    @Autowired
    private IReunionService reunionService;

    @Autowired
    private IObservationService observationService;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private ReunionRepository reunionRepos;

    @Autowired
    private ObservationRepository observationRepos;

    @Autowired
    private LivrableRepository livrableRepos;

    @Autowired
    private EntityManager em;

    private Enseignant mona;
    private Enseignant hedi;
    private Enseignant salma;
    private Etudiant sami;
    private Etudiant lina;
    private Etudiant karim;
    private Entreprise acme;
    private Stage stageMonaSami;
    private Stage stageMonaLina;
    private Stage stageHediKarim;
    private Stage historiqueSami;

    @BeforeEach
    void creerDonnees() {
        mona = enseignantRepos.save(
                new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", "hash", "Informatique"));
        hedi = enseignantRepos.save(
                new Enseignant("Ayari", "Hedi", "hedi@test.tn", "hedi", "hash", "Informatique"));
        salma = enseignantRepos.save(
                new Enseignant("Karray", "Salma", "salma@test.tn", "salma", "hash", "Informatique"));
        sami = etudiantRepos.save(
                new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", "hash", "M001", "GL"));
        lina = etudiantRepos.save(
                new Etudiant("Gharbi", "Lina", "lina@test.tn", "lina", "hash", "M002", "RT"));
        karim = etudiantRepos.save(
                new Etudiant("Jaziri", "Karim", "karim@test.tn", "karim", "hash", "M003", "GL"));
        acme = entrepriseRepos.save(
                new Entreprise("ACME", "Rue 1", "Sfax", "Informatique", "contact@acme.tn"));

        // Stages crees par le service : les cinq etapes par defaut sont generees.
        Stage s1 = new Stage("Refonte du portail", date(2026, 2, 1), date(2026, 6, 30), "2025/2026", sami);
        s1.setEncadrant(mona);
        s1.setEntreprise(acme);
        stageMonaSami = stageService.creer(s1);

        Stage s2 = new Stage("Application mobile", date(2026, 3, 1), date(2026, 7, 31), "2025/2026", lina);
        s2.setEncadrant(mona);
        stageMonaLina = stageService.creer(s2);

        Stage s3 = new Stage("Migration de la base", date(2026, 2, 15), date(2026, 6, 15), "2025/2026", karim);
        s3.setEncadrant(hedi);
        stageHediKarim = stageService.creer(s3);

        // Stage ancien de Sami, encadre par une troisieme enseignante (hors espace de Mona).
        Stage s4 = new Stage("Site vitrine", date(2025, 2, 1), date(2025, 6, 30), "2024/2025", sami);
        s4.setEncadrant(salma);
        s4.setStatut(StatutStage.TERMINE);
        historiqueSami = stageRepos.saveAndFlush(s4);
        etapeService.genererEtapes(historiqueSami);
        for (Etape etape : etapeService.findByStage(historiqueSami.getId())) {
            etape.setStatut(StatutEtape.VALIDEE);
            etape.setDateValidation(new Date());
            etapeRepos.saveAndFlush(etape);
        }
        viderCache();
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    private String html(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private Etape etape(Long idStage, int index) {
        return etapeService.findByStage(idStage).get(index);
    }

    /** Fait passer une etape a SOUMISE sans passer par le service (reserve a ROLE_ETUDIANT). */
    private void rendreSoumise(Long idEtape) {
        Etape etape = etapeRepos.findById(idEtape).orElseThrow();
        etape.setStatut(StatutEtape.SOUMISE);
        etapeRepos.saveAndFlush(etape);
    }

    private String jour(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    // ------------------------------------------------------------------
    // Liste des etudiants
    // ------------------------------------------------------------------

    @Test
    void mesEtudiantsListeLesStagesEncadresEtLHistoriqueComplet() throws Exception {
        MvcResult result = mvc.perform(get("/enseignant").with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/mesEtudiants"))
                .andExpect(model().attributeExists("enseignant", "etudiants", "historiques", "progressions"))
                .andReturn();

        Map<String, Object> modele = result.getModelAndView().getModel();
        @SuppressWarnings("unchecked")
        List<Etudiant> etudiants = (List<Etudiant>) modele.get("etudiants");
        assertEquals(Set.of(sami.getId(), lina.getId()),
                etudiants.stream().map(Etudiant::getId).collect(Collectors.toSet()));

        @SuppressWarnings("unchecked")
        Map<Long, List<Stage>> historiques = (Map<Long, List<Stage>>) modele.get("historiques");
        assertEquals(List.of("Refonte du portail", "Site vitrine"),
                historiques.get(sami.getId()).stream().map(Stage::getSujet).toList());
        assertEquals(List.of("Application mobile"),
                historiques.get(lina.getId()).stream().map(Stage::getSujet).toList());

        @SuppressWarnings("unchecked")
        Map<Long, Integer> progressions = (Map<Long, Integer>) modele.get("progressions");
        assertEquals(0, progressions.get(stageMonaSami.getId()));
        assertEquals(100, progressions.get(historiqueSami.getId()));

        String page = html(result);
        assertTrue(page.contains("Sami"));
        assertTrue(page.contains("Lina"));
        assertTrue(page.contains("Refonte du portail"));
        // Le stage encadre par Salma apparait dans l'historique mais sans lien "Ouvrir la fiche".
        assertTrue(page.contains("Site vitrine"));
        assertTrue(page.contains("/enseignant/stage/" + stageMonaSami.getId() + "\""));
        assertFalse(page.contains("/enseignant/stage/" + historiqueSami.getId() + "\""));
        // Karim est suivi par Hedi : il n'apparait pas chez Mona.
        assertFalse(page.contains("Karim"));
    }

    @Test
    void unEnseignantNeVoitQueSesPropresEtudiants() throws Exception {
        MvcResult result = mvc.perform(get("/enseignant").with(user("hedi").roles("ENSEIGNANT")))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<Etudiant> etudiants = (List<Etudiant>) result.getModelAndView().getModel().get("etudiants");
        assertEquals(List.of(karim.getId()), etudiants.stream().map(Etudiant::getId).toList());

        String page = html(result);
        assertTrue(page.contains("Karim"));
        assertTrue(page.contains("Hedi"));
        assertFalse(page.contains("Sami"));
    }

    // ------------------------------------------------------------------
    // Fiche detaillee d'un stage
    // ------------------------------------------------------------------

    @Test
    void detailStageAfficheToutesLesSectionsDuSuivi() throws Exception {
        Stage stage = stageRepos.findById(stageMonaSami.getId()).orElseThrow();
        reunionService.ajouter(stage.getId(),
                new Reunion(date(2026, 4, 10), "presentiel", "Point avancement", null));
        observationService.ajouter(stage.getId(), mona.getId(),
                new Observation("Bon rythme de travail", "recommandation", null, null));
        livrableRepos.saveAndFlush(new Livrable("Rapport final", "Version PDF",
                "https://exemple.tn/rapport.pdf", stage));
        viderCache();

        MvcResult result = mvc.perform(get("/enseignant/stage/{id}", stage.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/detailStage"))
                .andExpect(model().attributeExists("stage", "etapes", "livrables", "reunions",
                        "observations", "progression"))
                .andReturn();

        Map<String, Object> modele = result.getModelAndView().getModel();
        assertEquals(5, ((Collection<?>) modele.get("etapes")).size());
        assertEquals(1, ((Collection<?>) modele.get("livrables")).size());
        assertEquals(1, ((Collection<?>) modele.get("reunions")).size());
        assertEquals(1, ((Collection<?>) modele.get("observations")).size());
        assertEquals(0, modele.get("progression"));

        String page = html(result);
        assertTrue(page.contains("Refonte du portail"));
        assertTrue(page.contains("Sami"));
        assertTrue(page.contains("ACME"));
        assertTrue(page.contains("Point avancement"));
        assertTrue(page.contains("Bon rythme de travail"));
        assertTrue(page.contains("Rapport final"));
        assertTrue(page.contains("https://exemple.tn/rapport.pdf"));
        assertTrue(page.contains("/enseignant/stage/" + stage.getId() + "/etapes"));
        assertTrue(page.contains("/enseignant/stage/" + stage.getId() + "/reunions"));
        assertTrue(page.contains("/enseignant/stage/" + stage.getId() + "/observations/nouvelle"));
        // L'observation appartient a Mona : les actions Modifier / Supprimer sont affichees.
        assertTrue(page.contains("/enseignant/observations/"));
    }

    // ------------------------------------------------------------------
    // Etapes : validation / rejet
    // ------------------------------------------------------------------

    @Test
    void pageEtapesAfficheLesActionsUniquementPourUneEtapeSoumise() throws Exception {
        Etape premiere = etape(stageMonaSami.getId(), 0);
        rendreSoumise(premiere.getId());
        viderCache();

        MvcResult result = mvc.perform(get("/enseignant/stage/{id}/etapes", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/etapes"))
                .andExpect(model().attributeExists("stage", "etapes", "progression"))
                .andReturn();

        String page = html(result);
        assertTrue(page.contains("Cadrage du sujet et analyse des besoins"));
        assertTrue(page.contains("/enseignant/etapes/" + premiere.getId() + "/valider"));
        assertTrue(page.contains("/enseignant/etapes/" + premiere.getId() + "/rejeter"));
        assertTrue(page.contains("SOUMISE"));
        // Les quatre autres etapes ne sont pas SOUMISE : aucun bouton pour elles.
        // Les etapes sont relues par le repository : la chaine de securite a vide
        // le SecurityContext du thread de test a la fin de la requete MockMvc.
        for (Etape autre : etapeRepos.findByStageOrderByOrdreAsc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow())) {
            if (!autre.getId().equals(premiere.getId())) {
                assertFalse(page.contains("/enseignant/etapes/" + autre.getId() + "/valider"));
                assertFalse(page.contains("/enseignant/etapes/" + autre.getId() + "/rejeter"));
            }
        }
    }

    @Test
    void validerUneEtapeSoumiseLaValideEtDemarreLeStage() throws Exception {
        Etape premiere = etape(stageMonaSami.getId(), 0);
        rendreSoumise(premiere.getId());
        viderCache();

        MvcResult result = mvc.perform(post("/enseignant/etapes/{id}/valider", premiere.getId())
                .with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/etapes"))
                .andExpect(flash().attributeExists("message"))
                .andReturn();
        assertFalse(result.getFlashMap().containsKey("erreur"));
        viderCache();

        Etape relue = etapeRepos.findById(premiere.getId()).orElseThrow();
        assertEquals(StatutEtape.VALIDEE, relue.getStatut());
        assertNotNull(relue.getDateValidation());
        assertEquals(StatutStage.EN_COURS,
                stageRepos.findById(stageMonaSami.getId()).orElseThrow().getStatut());
    }

    @Test
    void rejeterUneEtapeSoumiseLaRejetteSansDateDeValidation() throws Exception {
        Etape deuxieme = etape(stageMonaSami.getId(), 1);
        rendreSoumise(deuxieme.getId());
        viderCache();

        mvc.perform(post("/enseignant/etapes/{id}/rejeter", deuxieme.getId()).with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/etapes"))
                .andExpect(flash().attributeExists("message"));
        viderCache();

        Etape relue = etapeRepos.findById(deuxieme.getId()).orElseThrow();
        assertEquals(StatutEtape.REJETEE, relue.getStatut());
        assertNull(relue.getDateValidation());
        assertEquals(StatutStage.EN_COURS,
                stageRepos.findById(stageMonaSami.getId()).orElseThrow().getStatut());
    }

    @Test
    void validerUneEtapeNonSoumiseRenvoieUneErreurFlashSansRienChanger() throws Exception {
        Etape premiere = etape(stageMonaSami.getId(), 0);
        viderCache();

        MvcResult result = mvc.perform(post("/enseignant/etapes/{id}/valider", premiere.getId())
                .with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/etapes"))
                .andExpect(flash().attributeExists("erreur"))
                .andReturn();
        assertFalse(result.getFlashMap().containsKey("message"));
        viderCache();

        assertEquals(StatutEtape.EN_ATTENTE, etapeRepos.findById(premiere.getId()).orElseThrow().getStatut());
        assertEquals(StatutStage.EN_ATTENTE,
                stageRepos.findById(stageMonaSami.getId()).orElseThrow().getStatut());
    }

    // ------------------------------------------------------------------
    // Reunions
    // ------------------------------------------------------------------

    @Test
    void pageReunionsEtFormulaireAffichentLesDonneesAttendues() throws Exception {
        reunionService.ajouter(stageMonaSami.getId(),
                new Reunion(date(2026, 4, 10), "visioconference", "Point mi-parcours", null));
        viderCache();

        MvcResult liste = mvc.perform(get("/enseignant/stage/{id}/reunions", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/reunions"))
                .andExpect(model().attributeExists("stage", "reunions"))
                .andReturn();
        String pageListe = html(liste);
        assertTrue(pageListe.contains("10/04/2026"));
        assertTrue(pageListe.contains("visioconference"));
        assertTrue(pageListe.contains("Point mi-parcours"));
        assertTrue(pageListe.contains("/enseignant/stage/" + stageMonaSami.getId() + "/reunions/nouvelle"));
        assertTrue(pageListe.contains("/enseignant/reunions/"));
        assertTrue(pageListe.contains("_csrf"));

        MvcResult formulaire = mvc.perform(
                get("/enseignant/stage/{id}/reunions/nouvelle", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formReunion"))
                .andExpect(model().attribute("edition", false))
                .andExpect(model().attributeExists("stage", "reunion", "formAction"))
                .andReturn();
        String pageForm = html(formulaire);
        assertTrue(pageForm.contains("name=\"_csrf\""));
        assertTrue(pageForm.contains("action=\"/enseignant/stage/" + stageMonaSami.getId()
                + "/reunions/nouvelle\""));
        assertTrue(pageForm.contains("name=\"dateReunion\""));
        assertTrue(pageForm.contains("name=\"modalite\""));
        assertTrue(pageForm.contains("name=\"compteRendu\""));
    }

    @Test
    void creerModifierEtSupprimerUneReunion() throws Exception {
        MvcResult creation = mvc.perform(post("/enseignant/stage/{id}/reunions/nouvelle", stageMonaSami.getId())
                .with(MONA).with(csrf())
                .param("dateReunion", "2026-04-15")
                .param("modalite", "visioconference")
                .param("compteRendu", "Point mi-parcours"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/reunions"))
                .andExpect(flash().attributeExists("message"))
                .andReturn();
        assertFalse(creation.getFlashMap().containsKey("erreur"));
        viderCache();

        Stage stageRef = stageRepos.findById(stageMonaSami.getId()).orElseThrow();
        List<Reunion> reunions = reunionRepos.findByStageOrderByDateReunionDesc(stageRef);
        assertEquals(1, reunions.size());
        Reunion creee = reunions.get(0);
        assertEquals("2026-04-15", jour(creee.getDateReunion()));
        assertEquals("visioconference", creee.getModalite());
        assertEquals("Point mi-parcours", creee.getCompteRendu());
        assertEquals(stageMonaSami.getId(), creee.getStage().getId());

        MvcResult formulaire = mvc.perform(get("/enseignant/reunions/{id}/modifier", creee.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formReunion"))
                .andExpect(model().attribute("edition", true))
                .andReturn();
        String pageForm = html(formulaire);
        assertTrue(pageForm.contains("action=\"/enseignant/reunions/" + creee.getId() + "/modifier\""));
        assertTrue(pageForm.contains("2026-04-15"));
        assertTrue(pageForm.contains("Point mi-parcours"));

        mvc.perform(post("/enseignant/reunions/{id}/modifier", creee.getId())
                .with(MONA).with(csrf())
                .param("dateReunion", "2026-04-20")
                .param("modalite", "presentiel")
                .param("compteRendu", "Point reporte"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/reunions"))
                .andExpect(flash().attributeExists("message"));
        viderCache();

        Reunion modifiee = reunionRepos.findById(creee.getId()).orElseThrow();
        assertEquals("2026-04-20", jour(modifiee.getDateReunion()));
        assertEquals("presentiel", modifiee.getModalite());
        assertEquals("Point reporte", modifiee.getCompteRendu());
        assertEquals(stageMonaSami.getId(), modifiee.getStage().getId());

        mvc.perform(post("/enseignant/reunions/{id}/supprimer", creee.getId()).with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId() + "/reunions"))
                .andExpect(flash().attributeExists("message"));
        viderCache();

        assertTrue(reunionRepos.findByStageOrderByDateReunionDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());
        assertTrue(reunionRepos.findById(creee.getId()).isEmpty());
    }

    @Test
    void formulaireReunionInvalideResteSurLeFormulaireAvecLesMessages() throws Exception {
        // Date manquante : @NotNull sur Reunion.dateReunion
        MvcResult result = mvc.perform(post("/enseignant/stage/{id}/reunions/nouvelle", stageMonaSami.getId())
                .with(MONA).with(csrf())
                .param("modalite", "presentiel"))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formReunion"))
                .andExpect(model().attribute("edition", false))
                .andExpect(model().attributeHasFieldErrors("reunion", "dateReunion"))
                .andReturn();
        assertTrue(html(result).contains("erreur-champ"));
        viderCache();
        assertTrue(reunionRepos.findByStageOrderByDateReunionDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());

        // Date invalide sur une modification : la reunion existante reste intacte
        Reunion existante = reunionRepos.saveAndFlush(new Reunion(date(2026, 4, 10),
                "presentiel", "Original", stageRepos.findById(stageMonaSami.getId()).orElseThrow()));
        viderCache();

        mvc.perform(post("/enseignant/reunions/{id}/modifier", existante.getId())
                .with(MONA).with(csrf())
                .param("dateReunion", "pas-une-date")
                .param("compteRendu", "Modifie"))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formReunion"))
                .andExpect(model().attribute("edition", true))
                .andExpect(model().attributeHasFieldErrors("reunion", "dateReunion"));
        viderCache();

        Reunion relue = reunionRepos.findById(existante.getId()).orElseThrow();
        assertEquals("2026-04-10", jour(relue.getDateReunion()));
        assertEquals("Original", relue.getCompteRendu());
    }

    @Test
    void uneRequetePostSansJetonCsrfEstRefusee() throws Exception {
        mvc.perform(post("/enseignant/stage/{id}/reunions/nouvelle", stageMonaSami.getId())
                .with(MONA)
                .param("dateReunion", "2026-04-15"))
                .andExpect(status().isForbidden());
        viderCache();
        assertTrue(reunionRepos.findByStageOrderByDateReunionDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());
    }

    // ------------------------------------------------------------------
    // Observations
    // ------------------------------------------------------------------

    @Test
    void formulaireNouvelleObservationEstPreRempliEtProtegeParCsrf() throws Exception {
        MvcResult result = mvc.perform(
                get("/enseignant/stage/{id}/observations/nouvelle", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formObservation"))
                .andExpect(model().attribute("edition", false))
                .andExpect(model().attributeExists("observation", "stage", "formAction"))
                .andReturn();
        String page = html(result);
        assertTrue(page.contains("name=\"_csrf\""));
        assertTrue(page.contains("action=\"/enseignant/stage/" + stageMonaSami.getId()
                + "/observations/nouvelle\""));
        assertTrue(page.contains("name=\"contenu\""));
        assertTrue(page.contains("name=\"type\""));
    }

    @Test
    void creerModifierEtSupprimerUneObservation() throws Exception {
        MvcResult creation = mvc.perform(
                post("/enseignant/stage/{id}/observations/nouvelle", stageMonaSami.getId())
                        .with(MONA).with(csrf())
                        .param("type", "recommandation")
                        .param("contenu", "Ajouter des tests unitaires"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId()))
                .andExpect(flash().attributeExists("message"))
                .andReturn();
        assertFalse(creation.getFlashMap().containsKey("erreur"));
        viderCache();

        Stage stageRef = stageRepos.findById(stageMonaSami.getId()).orElseThrow();
        List<Observation> observations = observationRepos.findByStageOrderByDateCreationDesc(stageRef);
        assertEquals(1, observations.size());
        Observation creee = observations.get(0);
        assertEquals("recommandation", creee.getType());
        assertEquals("Ajouter des tests unitaires", creee.getContenu());
        assertEquals(mona.getId(), creee.getAuteur().getId());
        assertEquals(stageMonaSami.getId(), creee.getStage().getId());
        assertNotNull(creee.getDateCreation());
        String dateCreation = jour(creee.getDateCreation());

        MvcResult formulaire = mvc.perform(get("/enseignant/observations/{id}/modifier", creee.getId()).with(MONA))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formObservation"))
                .andExpect(model().attribute("edition", true))
                .andReturn();
        String pageForm = html(formulaire);
        assertTrue(pageForm.contains("action=\"/enseignant/observations/" + creee.getId() + "/modifier\""));
        assertTrue(pageForm.contains("Ajouter des tests unitaires"));

        mvc.perform(post("/enseignant/observations/{id}/modifier", creee.getId())
                .with(MONA).with(csrf())
                .param("type", "observation")
                .param("contenu", "Ajouter des tests d integration"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId()))
                .andExpect(flash().attributeExists("message"));
        viderCache();

        Observation modifiee = observationRepos.findById(creee.getId()).orElseThrow();
        assertEquals("observation", modifiee.getType());
        assertEquals("Ajouter des tests d integration", modifiee.getContenu());
        assertEquals(mona.getId(), modifiee.getAuteur().getId());
        assertEquals(stageMonaSami.getId(), modifiee.getStage().getId());
        assertEquals(dateCreation, jour(modifiee.getDateCreation()));

        mvc.perform(post("/enseignant/observations/{id}/supprimer", creee.getId()).with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId()))
                .andExpect(flash().attributeExists("message"));
        viderCache();

        assertTrue(observationRepos.findByStageOrderByDateCreationDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());
        assertTrue(observationRepos.findById(creee.getId()).isEmpty());
    }

    @Test
    void observationInvalideResteSurLeFormulaireAvecLesMessages() throws Exception {
        // Contenu trop court : @Size(min = 2) sur Observation.contenu
        mvc.perform(post("/enseignant/stage/{id}/observations/nouvelle", stageMonaSami.getId())
                .with(MONA).with(csrf())
                .param("type", "observation")
                .param("contenu", "a"))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formObservation"))
                .andExpect(model().attribute("edition", false))
                .andExpect(model().attributeHasFieldErrors("observation", "contenu"));
        viderCache();
        assertTrue(observationRepos.findByStageOrderByDateCreationDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());

        // Contenu manquant : @NotNull
        mvc.perform(post("/enseignant/stage/{id}/observations/nouvelle", stageMonaSami.getId())
                .with(MONA).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("enseignant/formObservation"))
                .andExpect(model().attributeHasFieldErrors("observation", "contenu"));
        viderCache();
        assertTrue(observationRepos.findByStageOrderByDateCreationDesc(
                stageRepos.findById(stageMonaSami.getId()).orElseThrow()).isEmpty());
    }

    @Test
    void uneObservationDUnStageTermineNeSeModifiePlus() throws Exception {
        Observation creee = observationService.ajouter(stageMonaSami.getId(), mona.getId(),
                new Observation("Observation initiale", "observation", null, null));
        Stage stage = stageRepos.findById(stageMonaSami.getId()).orElseThrow();
        stage.setStatut(StatutStage.TERMINE);
        stageRepos.saveAndFlush(stage);
        viderCache();

        // Les actions sont masquees sur la fiche du stage clos
        MvcResult fiche = mvc.perform(get("/enseignant/stage/{id}", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andReturn();
        String page = html(fiche);
        assertTrue(page.contains("Observation initiale"));
        assertFalse(page.contains("/enseignant/observations/nouvelle"));
        assertFalse(page.contains("/observations/" + creee.getId() + "/modifier"));
        assertFalse(page.contains("/observations/" + creee.getId() + "/supprimer"));

        // Et le service refuse malgre un POST direct
        MvcResult result = mvc.perform(post("/enseignant/observations/{id}/modifier", creee.getId())
                .with(MONA).with(csrf())
                .param("type", "observation")
                .param("contenu", "Tentative de modification"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/enseignant/stage/" + stageMonaSami.getId()))
                .andExpect(flash().attributeExists("erreur"))
                .andReturn();
        assertFalse(result.getFlashMap().containsKey("message"));

        mvc.perform(post("/enseignant/observations/{id}/supprimer", creee.getId()).with(MONA).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erreur"));
        viderCache();

        Observation relue = observationRepos.findById(creee.getId()).orElseThrow();
        assertEquals("Observation initiale", relue.getContenu());
    }

    @Test
    void unEnseignantNeModifiePasUneObservationRedigeeParUnCollegue() throws Exception {
        // Observation redigee par Hedi sur le stage dont Mona est l'encadrante
        Observation deHedi = observationService.ajouter(stageMonaSami.getId(), hedi.getId(),
                new Observation("Observation de Hedi", "observation", null, null));
        viderCache();

        // Sur la fiche, les actions de Mona ne s'appliquent pas a cette observation
        MvcResult fiche = mvc.perform(get("/enseignant/stage/{id}", stageMonaSami.getId()).with(MONA))
                .andExpect(status().isOk())
                .andReturn();
        String page = html(fiche);
        assertTrue(page.contains("Observation de Hedi"));
        assertFalse(page.contains("/observations/" + deHedi.getId() + "/modifier"));
        assertFalse(page.contains("/observations/" + deHedi.getId() + "/supprimer"));

        mvc.perform(get("/enseignant/observations/{id}/modifier", deHedi.getId()).with(MONA))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/observations/{id}/modifier", deHedi.getId())
                .with(MONA).with(csrf())
                .param("type", "observation")
                .param("contenu", "Tentative de Mona"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/observations/{id}/supprimer", deHedi.getId())
                .with(MONA).with(csrf()))
                .andExpect(status().isForbidden());
        viderCache();

        assertEquals("Observation de Hedi",
                observationRepos.findById(deHedi.getId()).orElseThrow().getContenu());
    }

    // ------------------------------------------------------------------
    // Cloisonnement entre enseignants
    // ------------------------------------------------------------------

    @Test
    void unEnseignantNAccedePasAuxStagesNiAuxSuivisDUnCollegue() throws Exception {
        Etape premiere = etape(stageMonaSami.getId(), 0);
        rendreSoumise(premiere.getId());
        Reunion reunion = reunionService.ajouter(stageMonaSami.getId(),
                new Reunion(date(2026, 4, 10), "presentiel", "Point", null));
        Observation observation = observationService.ajouter(stageMonaSami.getId(), mona.getId(),
                new Observation("Observation de Mona", "observation", null, null));
        viderCache();

        for (String url : new String[] {
                "/enseignant/stage/" + stageMonaSami.getId(),
                "/enseignant/stage/" + stageMonaSami.getId() + "/etapes",
                "/enseignant/stage/" + stageMonaSami.getId() + "/reunions",
                "/enseignant/stage/" + stageMonaSami.getId() + "/reunions/nouvelle",
                "/enseignant/reunions/" + reunion.getId() + "/modifier",
                "/enseignant/stage/" + stageMonaSami.getId() + "/observations/nouvelle",
                "/enseignant/observations/" + observation.getId() + "/modifier" }) {
            mvc.perform(get(url).with(user("hedi").roles("ENSEIGNANT")))
                    .andExpect(status().isForbidden());
        }

        mvc.perform(post("/enseignant/etapes/{id}/valider", premiere.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/etapes/{id}/rejeter", premiere.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/stage/{id}/reunions/nouvelle", stageMonaSami.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf())
                .param("dateReunion", "2026-05-01"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/reunions/{id}/modifier", reunion.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf())
                .param("dateReunion", "2026-05-01"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/reunions/{id}/supprimer", reunion.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/stage/{id}/observations/nouvelle", stageMonaSami.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf())
                .param("contenu", "Intrusion"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/enseignant/observations/{id}/supprimer", observation.getId())
                .with(user("hedi").roles("ENSEIGNANT")).with(csrf()))
                .andExpect(status().isForbidden());
        viderCache();

        Stage stageRef = stageRepos.findById(stageMonaSami.getId()).orElseThrow();
        assertEquals(StatutEtape.SOUMISE, etapeRepos.findById(premiere.getId()).orElseThrow().getStatut());
        assertEquals(1, reunionRepos.findByStageOrderByDateReunionDesc(stageRef).size());
        assertEquals(1, observationRepos.findByStageOrderByDateCreationDesc(stageRef).size());
    }

    @Test
    void unEtudiantNePeutPasOuvrirLEspaceEnseignant() throws Exception {
        mvc.perform(get("/enseignant").with(user("sami").roles("ETUDIANT")))
                .andExpect(status().isForbidden());
    }
}
