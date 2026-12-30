package spring.stage.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.data.domain.PageRequest;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.model.StatutStage;

/**
 * Jeu de donnees : sami a trois stages (2024 et 2025 termines, 2026 en cours),
 * lina en a un, en attente et sans encadrant.
 */
class StageRepositoryTest extends RepositoryTest {

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    private Etudiant sami;
    private Etudiant lina;
    private Enseignant mona;
    private Entreprise acme;

    @BeforeEach
    void creerDonnees() {
        sami = nouvelEtudiant("sami", "M001");
        lina = nouvelEtudiant("lina", "M002");
        mona = nouvelEnseignant("mona");
        acme = nouvelleEntreprise("ACME");
        em.persist(sami);
        em.persist(lina);
        em.persist(mona);
        em.persist(acme);

        enregistrer(nouveauStage("Stage 2025", 2025, StatutStage.TERMINE, sami), mona);
        enregistrer(nouveauStage("Stage 2024", 2024, StatutStage.TERMINE, sami), mona);
        enregistrer(nouveauStage("Stage 2026", 2026, StatutStage.EN_COURS, sami), mona);
        enregistrer(nouveauStage("Stage Lina", 2026, StatutStage.EN_ATTENTE, lina), null);
        viderCache();
    }

    private void enregistrer(Stage stage, Enseignant encadrant) {
        stage.setEncadrant(encadrant);
        if (encadrant != null)
            stage.setEntreprise(acme);
        stageRepos.save(stage);
    }

    private List<String> sujets(List<Stage> stages) {
        return stages.stream().map(Stage::getSujet).toList();
    }

    @Test
    void tousLesChampsSontRelus() {
        Stage stage = stageRepos.findByEtudiantAndStatut(sami, StatutStage.EN_COURS);

        assertEquals("Stage 2026", stage.getSujet());
        assertEquals("2025/2026", stage.getAnneeUniversitaire());
        assertEquals(date(2026, 2, 1).getTime(), stage.getDateDebut().getTime());
        assertEquals("sami", stage.getEtudiant().getUsername());
        assertEquals("mona", stage.getEncadrant().getUsername());
        assertEquals("ACME", stage.getEntreprise().getRaisonSociale());
    }

    @Test
    void historiqueDuPlusRecentAuPlusAncien() {
        assertEquals(List.of("Stage 2026", "Stage 2025", "Stage 2024"),
                sujets(stageRepos.findByEtudiantOrderByDateDebutDesc(sami)));
    }

    @Test
    void stageParEtudiantEtStatut() {
        assertNull(stageRepos.findByEtudiantAndStatut(lina, StatutStage.EN_COURS));
        // Deux stages termines : la methode est reservee a EN_COURS
        assertThrows(IncorrectResultSizeDataAccessException.class,
                () -> stageRepos.findByEtudiantAndStatut(sami, StatutStage.TERMINE));
    }

    @Test
    void stagesParEncadrant() {
        assertEquals(3, stageRepos.findByEncadrant(mona).size());
        assertEquals(List.of("Stage Lina"), sujets(stageRepos.findByEncadrantIsNull()));
    }

    @Test
    void statistiques() {
        assertEquals(2, stageRepos.countByStatut(StatutStage.TERMINE));
        assertEquals(0, stageRepos.countByStatut(StatutStage.ANNULE));
        assertEquals(3, stageRepos.countByEntreprise(acme));
        assertEquals(3, stageRepos.countByEncadrant(mona));
    }

    @Test
    void etudiantObligatoire() {
        Stage sansEtudiant = nouveauStage("Sans etudiant", 2026, StatutStage.EN_ATTENTE, null);

        assertThrows(DataIntegrityViolationException.class, () -> stageRepos.saveAndFlush(sansEtudiant));
    }

    @Test
    void rechercheEntreprise() {
        entrepriseRepos.save(nouvelleEntreprise("Autre"));

        assertEquals("Sfax", entrepriseRepos.findByRaisonSocialeLikeIgnoreCase("%acm%", PageRequest.of(0, 5))
                .getContent().get(0).getVille());
    }
}
