package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import jakarta.persistence.EntityManager;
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
 * Regles metier de IStageService.
 * Le role "tous" evite de rejouer le contexte a chaque etape d'un scenario ;
 * les tests de securite surchargent le role avec @WithMockUser sur la methode.
 */
@SpringBootTest
@Transactional
@WithMockUser(roles = { "ADMIN", "ENSEIGNANT", "ETUDIANT" })
class StageServiceTest {

    @Autowired
    private IStageService stageService;

    @Autowired
    private IEtapeService etapeService;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private EntityManager em;

    private Etudiant sami;
    private Etudiant lina;
    private Enseignant mona;
    private Enseignant hedi;
    private Entreprise acme;

    @BeforeEach
    void creerDonnees() {
        sami = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", "hash", "M001", "GL"));
        lina = etudiantRepos.save(new Etudiant("Gharbi", "Lina", "lina@test.tn", "lina", "hash", "M002", "RT"));
        mona = enseignantRepos.save(new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", "hash", "Informatique"));
        hedi = enseignantRepos.save(new Enseignant("Ayari", "Hedi", "hedi@test.tn", "hedi", "hash", "Informatique"));
        acme = entrepriseRepos.save(new Entreprise("ACME", "Rue 1", "Sfax", "Informatique", "contact@acme.tn"));
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    private Stage nouveauStage(String sujet, int annee, Etudiant etudiant) {
        return new Stage(sujet, date(annee, 2, 1), date(annee, 6, 30), (annee - 1) + "/" + annee, etudiant);
    }

    private Stage enregistrerStage(String sujet, int annee, StatutStage statut,
            Etudiant etudiant, Enseignant encadrant) {
        Stage stage = nouveauStage(sujet, annee, etudiant);
        stage.setStatut(statut);
        stage.setEncadrant(encadrant);
        stage.setEntreprise(acme);
        return stageRepos.saveAndFlush(stage);
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    @Test
    void creerGenereLesCinqEtapesParDefautEtLeStatutEN_ATTENTE() {
        Stage stage = stageService.creer(nouveauStage("Refonte du portail", 2026, sami));

        assertNotNull(stage.getId());
        viderCache();

        Stage relu = stageService.findById(stage.getId());
        assertEquals(StatutStage.EN_ATTENTE, relu.getStatut());
        assertEquals("sami", relu.getEtudiant().getUsername());

        List<Etape> etapes = etapeService.findByStage(stage.getId());
        assertEquals(EtapeServiceImpl.ETAPES_PAR_DEFAUT.size(), etapes.size());
        assertEquals(EtapeServiceImpl.ETAPES_PAR_DEFAUT,
                etapes.stream().map(Etape::getLibelle).toList());
        assertEquals(List.of(1, 2, 3, 4, 5), etapes.stream().map(Etape::getOrdre).toList());
        assertTrue(etapes.stream().allMatch(e -> e.getStatut() == StatutEtape.EN_ATTENTE));
        assertTrue(etapes.stream().allMatch(e -> e.getStage().getId().equals(stage.getId())));
    }

    @Test
    void creerRefuseLesDonneesInvalides() {
        Stage avecId = nouveauStage("Avec id", 2026, sami);
        avecId.setId(99L);
        assertThrows(IllegalArgumentException.class, () -> stageService.creer(avecId));

        assertThrows(IllegalArgumentException.class,
                () -> stageService.creer(nouveauStage("Sans etudiant", 2026, null)));

        Etudiant inconnu = new Etudiant("X", "Y", "x@test.tn", "x", "hash", "M999", "GL");
        inconnu.setId(999999L);
        assertThrows(NoSuchElementException.class,
                () -> stageService.creer(nouveauStage("Etudiant inconnu", 2026, inconnu)));

        Stage datesInversees = nouveauStage("Dates inversees", 2026, sami);
        datesInversees.setDateFin(date(2026, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> stageService.creer(datesInversees));

        Stage dejaTermine = nouveauStage("Deja termine", 2026, sami);
        dejaTermine.setStatut(StatutStage.TERMINE);
        assertThrows(IllegalArgumentException.class, () -> stageService.creer(dejaTermine));

        // Un seul stage EN_COURS par etudiant, des la creation
        enregistrerStage("Stage en cours", 2025, StatutStage.EN_COURS, sami, mona);
        Stage deuxiemeEnCours = nouveauStage("Deuxieme en cours", 2026, sami);
        deuxiemeEnCours.setStatut(StatutStage.EN_COURS);
        assertThrows(IllegalStateException.class, () -> stageService.creer(deuxiemeEnCours));
    }

    @Test
    void historiqueTrieEtStagesParEncadrant() {
        enregistrerStage("Stage 2024", 2024, StatutStage.TERMINE, sami, mona);
        enregistrerStage("Stage 2026", 2026, StatutStage.EN_COURS, sami, mona);
        enregistrerStage("Stage 2025", 2025, StatutStage.TERMINE, sami, hedi);
        enregistrerStage("Stage Lina", 2026, StatutStage.EN_ATTENTE, lina, hedi);
        viderCache();

        assertEquals(List.of("Stage 2026", "Stage 2025", "Stage 2024"),
                stageService.findByEtudiant(sami.getId()).stream().map(Stage::getSujet).toList());
        assertEquals(List.of("Stage 2026", "Stage 2024"),
                stageService.findByEncadrant(mona.getId()).stream().map(Stage::getSujet).toList());
        assertEquals(List.of("Stage Lina", "Stage 2025"),
                stageService.findByEncadrant(hedi.getId()).stream().map(Stage::getSujet).toList());
        assertEquals("Stage 2026", stageService.findEnCours(sami.getId()).getSujet());
        assertNull(stageService.findEnCours(lina.getId()));
    }

    @Test
    void idsInconnusLeventNoSuchElementException() {
        assertThrows(NoSuchElementException.class, () -> stageService.findById(-1L));
        assertThrows(NoSuchElementException.class, () -> stageService.findByEtudiant(-1L));
        assertThrows(NoSuchElementException.class, () -> stageService.findEnCours(-1L));
        assertThrows(NoSuchElementException.class, () -> stageService.findByEncadrant(-1L));
        assertThrows(NoSuchElementException.class, () -> stageService.calculerProgression(-1L));
    }

    @Test
    void affecterEntrepriseRattacheLentrepriseAuStage() {
        Stage stage = stageService.creer(nouveauStage("Stage sans entreprise", 2026, sami));
        assertNull(stageService.findById(stage.getId()).getEntreprise());

        stageService.affecterEntreprise(stage.getId(), acme.getId());
        viderCache();
        assertEquals("ACME", stageService.findById(stage.getId()).getEntreprise().getRaisonSociale());

        assertThrows(IllegalArgumentException.class, () -> stageService.affecterEntreprise(stage.getId(), null));
        assertThrows(NoSuchElementException.class, () -> stageService.affecterEntreprise(-1L, acme.getId()));
        assertThrows(NoSuchElementException.class, () -> stageService.affecterEntreprise(stage.getId(), -1L));
    }

    @Test
    void changerStatutRespecteLesRegles() {
        enregistrerStage("Stage deja en cours", 2025, StatutStage.EN_COURS, sami, mona);
        Stage stage = stageService.creer(nouveauStage("Stage a faire evoluer", 2026, sami));
        viderCache();

        // Un deuxieme EN_COURS est refuse
        assertThrows(IllegalStateException.class,
                () -> stageService.changerStatut(stage.getId(), StatutStage.EN_COURS));
        // TERMINE exige toutes les etapes VALIDEE
        assertThrows(IllegalStateException.class,
                () -> stageService.changerStatut(stage.getId(), StatutStage.TERMINE));
        assertThrows(IllegalArgumentException.class,
                () -> stageService.changerStatut(stage.getId(), null));
        assertThrows(NoSuchElementException.class,
                () -> stageService.changerStatut(-1L, StatutStage.ANNULE));

        for (Etape etape : etapeService.findByStage(stage.getId())) {
            etape.setStatut(StatutEtape.VALIDEE);
            etapeRepos.saveAndFlush(etape);
        }
        stageService.changerStatut(stage.getId(), StatutStage.TERMINE);
        viderCache();
        assertEquals(StatutStage.TERMINE, stageService.findById(stage.getId()).getStatut());

        // Annulation : toujours possible
        stageService.changerStatut(stage.getId(), StatutStage.ANNULE);
        viderCache();
        assertEquals(StatutStage.ANNULE, stageService.findById(stage.getId()).getStatut());
    }

    @Test
    void calculerProgressionCompteLesEtapesValidees() {
        Stage stage = stageService.creer(nouveauStage("Progression", 2026, sami));
        viderCache();
        assertEquals(0, stageService.calculerProgression(stage.getId()));

        List<Etape> etapes = etapeService.findByStage(stage.getId());
        etapes.get(0).setStatut(StatutEtape.VALIDEE);
        etapes.get(1).setStatut(StatutEtape.VALIDEE);
        etapeRepos.saveAllAndFlush(List.of(etapes.get(0), etapes.get(1)));
        viderCache();
        assertEquals(40, stageService.calculerProgression(stage.getId()));

        for (Etape etape : etapeService.findByStage(stage.getId())) {
            etape.setStatut(StatutEtape.VALIDEE);
            etapeRepos.saveAndFlush(etape);
        }
        viderCache();
        assertEquals(100, stageService.calculerProgression(stage.getId()));

        // Un stage sans etape ne divise pas par zero
        Stage sansEtape = stageRepos.saveAndFlush(nouveauStage("Sans etape", 2026, lina));
        assertEquals(0, stageService.calculerProgression(sansEtape.getId()));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantPeutLireMaisPasGererLesStages() {
        Stage stage = enregistrerStage("Stage", 2026, StatutStage.EN_ATTENTE, sami, mona);

        assertEquals(1, stageService.findByEtudiant(sami.getId()).size());
        assertNotNull(stageService.findById(stage.getId()));
        assertEquals(0, stageService.calculerProgression(stage.getId()));

        assertThrows(AccessDeniedException.class,
                () -> stageService.creer(nouveauStage("Interdit", 2026, sami)));
        assertThrows(AccessDeniedException.class,
                () -> stageService.affecterEntreprise(stage.getId(), acme.getId()));
        assertThrows(AccessDeniedException.class,
                () -> stageService.changerStatut(stage.getId(), StatutStage.ANNULE));
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantPeutCreerEtFaireEvoluerUnStage() {
        Stage stage = stageService.creer(nouveauStage("Stage enseignant", 2026, sami));

        assertNotNull(stage.getId());
        assertEquals(5, etapeService.findByStage(stage.getId()).size());

        stageService.changerStatut(stage.getId(), StatutStage.ANNULE);
        viderCache();
        assertEquals(StatutStage.ANNULE, stageService.findById(stage.getId()).getStatut());
    }
}
