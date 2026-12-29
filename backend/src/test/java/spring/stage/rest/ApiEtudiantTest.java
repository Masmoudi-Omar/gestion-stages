package spring.stage.rest;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Date;
import java.util.GregorianCalendar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import jakarta.transaction.Transactional;

import spring.stage.model.Administrateur;
import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Livrable;
import spring.stage.model.Observation;
import spring.stage.model.Personne;
import spring.stage.model.Role;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.LivrableRepository;
import spring.stage.repository.ObservationRepository;
import spring.stage.repository.PersonneRepository;
import spring.stage.repository.RoleRepository;
import spring.stage.repository.StageRepository;

/**
 * Tests d'integration de l'API REST de l'etudiant (contrat docs/api-contract.md) :
 * login JWT, historique et detail des stages, etapes et soumission, CRUD des
 * livrables, observations, cloisonnement entre etudiants et format d'erreur.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiEtudiantTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private RoleRepository roleRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private LivrableRepository livrableRepos;

    @Autowired
    private ObservationRepository observationRepos;

    @Autowired
    private PasswordEncoder encoder;

    private Etudiant sami;
    private Etudiant lina;
    private Administrateur admin;
    private Enseignant mona;
    private Stage stageSami;
    private Stage historiqueSami;
    private Stage stageLina;
    private Etape etapeSoumiseSami;
    private Etape etapeEnAttenteSami;
    private Etape etapeLina;
    private Livrable livrableSami;
    private Livrable livrableLina;

    @BeforeEach
    void creerDonnees() {
        Role roleEtudiant = roleRepos.saveAndFlush(new Role("ROLE_ETUDIANT", "Etudiant stagiaire"));
        Role roleAdmin = roleRepos.saveAndFlush(new Role("ROLE_ADMIN", "Administrateur"));
        String hash = encoder.encode("secret");

        sami = new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", hash, "M001", "GL");
        sami.getRoles().add(roleEtudiant);
        sami = etudiantRepos.saveAndFlush(sami);

        lina = new Etudiant("Gharbi", "Lina", "lina@test.tn", "lina", hash, "M002", "RT");
        lina.getRoles().add(roleEtudiant);
        lina = etudiantRepos.saveAndFlush(lina);

        admin = new Administrateur("Admin", "Un", "admin@test.tn", "admin", hash);
        admin.getRoles().add(roleAdmin);
        admin = (Administrateur) personneRepos.saveAndFlush(admin);

        mona = enseignantRepos.saveAndFlush(
                new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", hash, "Informatique"));

        Entreprise technoSoft = entrepriseRepos.saveAndFlush(
                new Entreprise("TechnoSoft", "5 avenue Habib Bourguiba", "Sfax", "Logiciel", "contact@technosoft.tn"));

        // Sami : un stage courant (2 etapes validees sur 5 = 40 %) et un historique TERMINE (100 %).
        Stage s1 = new Stage("Refonte du portail intranet",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", sami);
        s1.setEntreprise(technoSoft);
        s1.setEncadrant(mona);
        s1.setStatut(StatutStage.EN_COURS);
        stageSami = stageRepos.saveAndFlush(s1);

        Stage s2 = new Stage("Developpement d'une application web de gestion de stock",
                date(2025, 9, 15), date(2026, 6, 30), "2025/2026", sami);
        s2.setEntreprise(technoSoft);
        s2.setEncadrant(mona);
        s2.setStatut(StatutStage.TERMINE);
        historiqueSami = stageRepos.saveAndFlush(s2);

        Etape e1 = etapeValidee("Cadrage du sujet et analyse des besoins", 1, stageSami);
        Etape e2 = etapeValidee("Conception et modelisation", 2, stageSami);
        etapeSoumiseSami = etape("Developpement et implementation", 3, StatutEtape.SOUMISE, stageSami);
        etapeEnAttenteSami = etape("Tests et validation", 4, StatutEtape.EN_ATTENTE, stageSami);
        etape("Redaction du rapport final", 5, StatutEtape.EN_ATTENTE, stageSami);
        for (int i = 1; i <= 5; i++)
            etapeValidee("Etape " + i, i, historiqueSami);

        // Lina : un stage courant avec une etape, un livrable et une observation.
        Stage s3 = new Stage("Application mobile de suivi des livraisons",
                date(2026, 9, 14), date(2027, 6, 30), "2026/2027", lina);
        s3.setEntreprise(technoSoft);
        s3.setEncadrant(mona);
        s3.setStatut(StatutStage.EN_COURS);
        stageLina = stageRepos.saveAndFlush(s3);
        etapeLina = etape("Cadrage du sujet et analyse des besoins", 1, StatutEtape.EN_ATTENTE, stageLina);

        livrableSami = new Livrable("Cahier des charges", "Premiere version",
                "https://exemple.tn/cahier-des-charges", stageSami);
        livrableSami.setDateDepot(date(2026, 12, 5));
        livrableSami = livrableRepos.saveAndFlush(livrableSami);

        livrableLina = livrableRepos.saveAndFlush(new Livrable("Maquette Lina", null,
                "https://exemple.tn/maquette-lina", stageLina));

        observationRepos.saveAndFlush(new Observation(
                "Bon travail sur le cadrage. Poursuivre avec la maquette des ecrans principaux.",
                "recommandation", stageSami, mona));
        observationRepos.saveAndFlush(new Observation(
                "Observation privee de Lina", "observation", stageLina, mona));
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    private Etape etape(String libelle, int ordre, StatutEtape statut, Stage stage) {
        Etape etape = new Etape(libelle, ordre, null, stage);
        etape.setStatut(statut);
        return etapeRepos.saveAndFlush(etape);
    }

    private Etape etapeValidee(String libelle, int ordre, Stage stage) {
        Etape etape = new Etape(libelle, ordre, null, stage);
        etape.setStatut(StatutEtape.VALIDEE);
        etape.setDateValidation(date(2026, 10, 1));
        return etapeRepos.saveAndFlush(etape);
    }

    private String token(String username) throws Exception {
        String corps = "{\"username\":\"" + username + "\",\"password\":\"secret\"}";
        String json = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    // ------------------------------------------------------------------
    // Stages
    // ------------------------------------------------------------------

    @Test
    void mesStagesRenvoieLHistoriqueAvecProgressionEtRelations() throws Exception {
        mvc.perform(get("/api/stages").header("Authorization", "Bearer " + token("sami")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                // Le plus recent d'abord : stage courant de Sami.
                .andExpect(jsonPath("$[0].id").value(stageSami.getId()))
                .andExpect(jsonPath("$[0].sujet").value("Refonte du portail intranet"))
                .andExpect(jsonPath("$[0].dateDebut").value("2026-09-14"))
                .andExpect(jsonPath("$[0].dateFin").value("2027-06-30"))
                .andExpect(jsonPath("$[0].statut").value("EN_COURS"))
                .andExpect(jsonPath("$[0].anneeUniversitaire").value("2026/2027"))
                .andExpect(jsonPath("$[0].progression").value(40))
                .andExpect(jsonPath("$[0].entreprise").value("TechnoSoft"))
                .andExpect(jsonPath("$[0].villeEntreprise").value("Sfax"))
                .andExpect(jsonPath("$[0].encadrant").value("Mona Trabelsi"))
                .andExpect(jsonPath("$[0].etudiant").value("Sami Ben Ali"))
                // L'historique TERMINE suit.
                .andExpect(jsonPath("$[1].id").value(historiqueSami.getId()))
                .andExpect(jsonPath("$[1].statut").value("TERMINE"))
                .andExpect(jsonPath("$[1].progression").value(100));
    }

    @Test
    void detailStageEtCloisonnementEntreEtudiants() throws Exception {
        String samiToken = token("sami");

        mvc.perform(get("/api/stages/{id}", stageSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(stageSami.getId()))
                .andExpect(jsonPath("$.progression").value(40));

        // Stage d'une autre etudiante : 403 au format d'erreur unique.
        mvc.perform(get("/api/stages/{id}", stageLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mvc.perform(get("/api/stages/{id}", 999999L)
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Identifiant non numerique : 400, pas 500.
        mvc.perform(get("/api/stages/abc").header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400));
    }

    // ------------------------------------------------------------------
    // Etapes
    // ------------------------------------------------------------------

    @Test
    void etapesTrieesEtSoumission() throws Exception {
        String samiToken = token("sami");

        mvc.perform(get("/api/stages/{id}/etapes", stageSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].ordre").value(1))
                .andExpect(jsonPath("$[0].statut").value("VALIDEE"))
                .andExpect(jsonPath("$[0].dateValidation").value("2026-10-01"))
                .andExpect(jsonPath("$[0].stageId").value(stageSami.getId()))
                .andExpect(jsonPath("$[2].statut").value("SOUMISE"))
                .andExpect(jsonPath("$[3].statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$[3].dateValidation").isEmpty());

        // Soumission d'une etape EN_ATTENTE -> SOUMISE, sans date de validation.
        mvc.perform(put("/api/etapes/{id}/soumettre", etapeEnAttenteSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(etapeEnAttenteSami.getId()))
                .andExpect(jsonPath("$.statut").value("SOUMISE"))
                .andExpect(jsonPath("$.dateValidation").isEmpty())
                .andExpect(jsonPath("$.stageId").value(stageSami.getId()));

        Etape relue = etapeRepos.findById(etapeEnAttenteSami.getId()).orElseThrow();
        assertEquals(StatutEtape.SOUMISE, relue.getStatut());

        // Soumettre a nouveau une etape deja SOUMISE : 409.
        mvc.perform(put("/api/etapes/{id}/soumettre", etapeEnAttenteSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statut").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Etape d'une autre etudiante : 403 sans modification.
        mvc.perform(put("/api/etapes/{id}/soumettre", etapeLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403));
        assertEquals(StatutEtape.EN_ATTENTE,
                etapeRepos.findById(etapeLina.getId()).orElseThrow().getStatut());

        mvc.perform(put("/api/etapes/{id}/soumettre", 999999L)
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404));
    }

    // ------------------------------------------------------------------
    // Livrables
    // ------------------------------------------------------------------

    @Test
    void livrablesListeAjoutValidationModificationSuppression() throws Exception {
        String samiToken = token("sami");

        mvc.perform(get("/api/stages/{id}/livrables", stageSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titre").value("Cahier des charges"))
                .andExpect(jsonPath("$[0].description").value("Premiere version"))
                .andExpect(jsonPath("$[0].lien").value("https://exemple.tn/cahier-des-charges"))
                .andExpect(jsonPath("$[0].dateDepot").value("2026-12-05"))
                .andExpect(jsonPath("$[0].stageId").value(stageSami.getId()));

        // Ajout valide : 201 avec le livrable cree et sa date de depot.
        String corps = "{\"titre\":\"Maquette\",\"description\":\"Ecrans principaux\","
                + "\"lien\":\"https://exemple.tn/maquette\",\"stageId\":" + stageSami.getId() + "}";
        String reponse = mvc.perform(post("/api/livrables")
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.titre").value("Maquette"))
                .andExpect(jsonPath("$.description").value("Ecrans principaux"))
                .andExpect(jsonPath("$.lien").value("https://exemple.tn/maquette"))
                .andExpect(jsonPath("$.dateDepot", notNullValue()))
                .andExpect(jsonPath("$.stageId").value(stageSami.getId()))
                .andReturn().getResponse().getContentAsString();
        Number idCree = JsonPath.read(reponse, "$.id");
        assertEquals(2, livrableRepos.findByStageOrderByDateDepotDesc(
                stageRepos.findById(stageSami.getId()).orElseThrow()).size());

        // Validation : titre trop court et lien non http(s) -> 400 au format unique.
        String invalide = "{\"titre\":\"x\",\"description\":null,"
                + "\"lien\":\"javascript:alert(1)\",\"stageId\":" + stageSami.getId() + "}";
        mvc.perform(post("/api/livrables")
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(invalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertEquals(2, livrableRepos.findByStageOrderByDateDepotDesc(
                stageRepos.findById(stageSami.getId()).orElseThrow()).size());

        // Champ obligatoire manquant (stageId absent) -> 400.
        String sansStage = "{\"titre\":\"Maquette\",\"lien\":\"https://exemple.tn/maquette\"}";
        mvc.perform(post("/api/livrables")
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(sansStage))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400));

        // Ajout sur le stage d'une autre etudiante -> 403.
        String pourLina = "{\"titre\":\"Intrusion\",\"lien\":\"https://exemple.tn/intrusion\","
                + "\"stageId\":" + stageLina.getId() + "}";
        mvc.perform(post("/api/livrables")
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(pourLina))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403));

        // Modification : titre, description et lien changent, dateDepot et id restent.
        String modification = "{\"titre\":\"Maquette v2\",\"description\":\"Ecrans valides\","
                + "\"lien\":\"https://exemple.tn/maquette-v2\",\"stageId\":" + stageSami.getId() + "}";
        mvc.perform(put("/api/livrables/{id}", idCree.longValue())
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(modification))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idCree.longValue()))
                .andExpect(jsonPath("$.titre").value("Maquette v2"))
                .andExpect(jsonPath("$.description").value("Ecrans valides"))
                .andExpect(jsonPath("$.lien").value("https://exemple.tn/maquette-v2"))
                .andExpect(jsonPath("$.stageId").value(stageSami.getId()))
                .andExpect(jsonPath("$.dateDepot", notNullValue()));

        // Modification d'un livrable d'une autre etudiante -> 403.
        mvc.perform(put("/api/livrables/{id}", livrableLina.getId())
                        .header("Authorization", "Bearer " + samiToken)
                        .contentType(MediaType.APPLICATION_JSON).content(modification))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403));
        assertEquals("Maquette Lina",
                livrableRepos.findById(livrableLina.getId()).orElseThrow().getTitre());

        // Suppression : 204, puis 404.
        mvc.perform(delete("/api/livrables/{id}", idCree.longValue())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        assertFalse(livrableRepos.findById(idCree.longValue()).isPresent());

        mvc.perform(delete("/api/livrables/{id}", idCree.longValue())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404));

        // Suppression d'un livrable d'une autre etudiante -> 403, toujours en base.
        mvc.perform(delete("/api/livrables/{id}", livrableLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden());
        assertEquals(true, livrableRepos.findById(livrableLina.getId()).isPresent());
    }

    // ------------------------------------------------------------------
    // Observations
    // ------------------------------------------------------------------

    @Test
    void observationsAvecAuteurEtCloisonnement() throws Exception {
        String samiToken = token("sami");

        mvc.perform(get("/api/stages/{id}/observations", stageSami.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].contenu").value(
                        "Bon travail sur le cadrage. Poursuivre avec la maquette des ecrans principaux."))
                .andExpect(jsonPath("$[0].type").value("recommandation"))
                .andExpect(jsonPath("$[0].dateCreation", notNullValue()))
                .andExpect(jsonPath("$[0].auteur").value("Mona Trabelsi"))
                .andExpect(jsonPath("$[0].stageId").value(stageSami.getId()));

        mvc.perform(get("/api/stages/{id}/observations", stageLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403));

        mvc.perform(get("/api/stages/{id}/observations", 999999L)
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404));
    }

    // ------------------------------------------------------------------
    // Securite de l'API
    // ------------------------------------------------------------------

    @Test
    void apiExigeUnJetonEtudiant() throws Exception {
        mvc.perform(get("/api/stages"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statut").value(401));
        mvc.perform(get("/api/stages").header("Authorization", "Bearer jeton.invalide"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statut").value(401));

        // Un administrateur authentifie n'a pas acces a l'espace etudiant.
        mvc.perform(get("/api/stages").header("Authorization", "Bearer " + token("admin")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statut").value(403));

        // Les etapes et livrables d'un autre etudiant ne fuient pas par l'URL.
        String samiToken = token("sami");
        mvc.perform(get("/api/stages/{id}/etapes", stageLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/stages/{id}/livrables", stageLina.getId())
                        .header("Authorization", "Bearer " + samiToken))
                .andExpect(status().isForbidden());
    }
}
