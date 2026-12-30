package spring.stage.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import jakarta.validation.ConstraintViolationException;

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

/**
 * Le suivi d'un stage (etapes, livrables, reunions, observations) et les cascades.
 */
class SuiviStageRepositoryTest extends RepositoryTest {

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private LivrableRepository livrableRepos;

    @Autowired
    private ReunionRepository reunionRepos;

    @Autowired
    private ObservationRepository observationRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private PersonneRepository personneRepos;

    private Etudiant sami;
    private Enseignant mona;
    private Entreprise acme;
    private Stage stage;

    // Seul le stage est enregistre : la cascade enregistre son suivi
    @BeforeEach
    void creerStageAvecSuivi() {
        sami = nouvelEtudiant("sami", "M001");
        mona = nouvelEnseignant("mona");
        acme = nouvelleEntreprise("ACME");
        em.persist(sami);
        em.persist(mona);
        em.persist(acme);

        stage = nouveauStage("Stage 2026", 2026, StatutStage.EN_COURS, sami);
        stage.setEncadrant(mona);
        stage.setEntreprise(acme);
        stage.getEtapes().add(new Etape("Rapport", 2, date(2026, 6, 1), stage));
        stage.getEtapes().add(new Etape("Cahier des charges", 1, date(2026, 3, 1), stage));
        stage.getLivrables().add(new Livrable("Code", "Depot Git", "https://test.tn/code", stage));
        stage.getReunions().add(new Reunion(date(2026, 3, 5), "presentiel", "Premier point", stage));
        stage.getReunions().add(new Reunion(date(2026, 4, 5), "visioconference", null, stage));
        stage.getObservations().add(new Observation("Bon debut", "observation", stage, mona));
        stageRepos.save(stage);
        viderCache();
    }

    @Test
    void enregistrerUnStageEnregistreSonSuivi() {
        List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(stage);
        assertEquals(List.of("Cahier des charges", "Rapport"), etapes.stream().map(Etape::getLibelle).toList());
        assertEquals(StatutEtape.EN_ATTENTE, etapes.get(0).getStatut());

        Livrable livrable = livrableRepos.findByStageOrderByDateDepotDesc(stage).get(0);
        assertEquals("https://test.tn/code", livrable.getLien());

        assertEquals(List.of("visioconference", "presentiel"),
                reunionRepos.findByStageOrderByDateReunionDesc(stage).stream().map(Reunion::getModalite).toList());

        assertEquals("Bon debut", observationRepos.findByStageOrderByDateCreationDesc(stage).get(0).getContenu());
        assertEquals("mona", observationRepos.findByAuteur(mona).get(0).getAuteur().getUsername());
    }

    @Test
    void supprimerUnStageSupprimeSeulementSonSuivi() {
        stageRepos.deleteById(stage.getId());
        viderCache();

        assertTrue(etapeRepos.findByStageOrderByOrdreAsc(stage).isEmpty());
        assertTrue(livrableRepos.findByStageOrderByDateDepotDesc(stage).isEmpty());
        assertTrue(reunionRepos.findByStageOrderByDateReunionDesc(stage).isEmpty());
        assertTrue(observationRepos.findByAuteur(mona).isEmpty());

        assertTrue(personneRepos.existsById(sami.getId()));
        assertTrue(personneRepos.existsById(mona.getId()));
        assertTrue(entrepriseRepos.existsById(acme.getId()));
    }

    @Test
    void supprimerUneEntrepriseUtiliseeEstRefuse() {
        entrepriseRepos.deleteById(acme.getId());
        assertThrows(DataIntegrityViolationException.class, () -> entrepriseRepos.flush());
    }

    @Test
    void supprimerUnEtudiantAvecStageEstRefuse() {
        personneRepos.deleteById(sami.getId());
        assertThrows(DataIntegrityViolationException.class, () -> personneRepos.flush());
    }

    @Test
    void supprimerUnEncadrantAvecStageEstRefuse() {
        personneRepos.deleteById(mona.getId());
        assertThrows(DataIntegrityViolationException.class, () -> personneRepos.flush());
    }

    @Test
    void statutEtapeMisAJour() {
        Etape etape = etapeRepos.findByStageOrderByOrdreAsc(stage).get(0);
        etape.setStatut(StatutEtape.VALIDEE);
        etape.setDateValidation(date(2026, 3, 2));
        etapeRepos.saveAndFlush(etape);
        em.clear();

        assertEquals(StatutEtape.VALIDEE, etapeRepos.findById(etape.getId()).get().getStatut());
    }

    @Test
    void lienDeLivrableDangereuxRefuse() {
        Livrable livrable = new Livrable("Piege", null, "javascript:alert(1)", stage);
        assertThrows(ConstraintViolationException.class, () -> livrableRepos.saveAndFlush(livrable));
    }
}
