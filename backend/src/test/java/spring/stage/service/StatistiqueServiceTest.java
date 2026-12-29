package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.GregorianCalendar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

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

@SpringBootTest
@Transactional
@WithMockUser(roles = "ADMIN")
class StatistiqueServiceTest {

    @Autowired
    private IStatistiqueService service;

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

    private Stage stage(String sujet, Etudiant etudiant, StatutStage statut) {
        Stage stage = new Stage(sujet,
                new GregorianCalendar(2026, 1, 1).getTime(),
                new GregorianCalendar(2026, 5, 30).getTime(),
                "2025/2026", etudiant);
        stage.setStatut(statut);
        return stageRepos.save(stage);
    }

    private void etape(Stage stage, StatutEtape statut) {
        Etape etape = new Etape("Etape " + statut, 1, null, stage);
        etape.setStatut(statut);
        etapeRepos.saveAndFlush(etape);
    }

    @Test
    void compteursParStatutEntrepriseEncadrantEtProgressionMoyenne() {
        Etudiant e1 = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn",
                "sami", "hash", "M001", "GL"));
        Etudiant e2 = etudiantRepos.save(new Etudiant("Gharbi", "Nour", "nour@test.tn",
                "nour", "hash", "M002", "GL"));
        Enseignant mona = enseignantRepos.save(new Enseignant("Trabelsi", "Mona",
                "mona@test.tn", "mona", "hash", "Informatique"));
        Enseignant zribi = enseignantRepos.save(new Enseignant("Zribi", "Hedi",
                "hedi@test.tn", "hedi", "hash", "Informatique"));
        Entreprise alpha = entrepriseRepos.save(new Entreprise("Alpha", "Rue 1", "Sfax",
                "Informatique", "a@test.tn"));
        Entreprise beta = entrepriseRepos.save(new Entreprise("Beta", "Rue 2", "Tunis",
                "Services", "b@test.tn"));

        Stage s1 = stage("Stage un", e1, StatutStage.EN_COURS);
        s1.setEntreprise(alpha);
        s1.setEncadrant(mona);
        stageRepos.saveAndFlush(s1);
        etape(s1, StatutEtape.VALIDEE);
        etape(s1, StatutEtape.EN_ATTENTE);

        Stage s2 = stage("Stage deux", e2, StatutStage.TERMINE);
        s2.setEntreprise(alpha);
        s2.setEncadrant(zribi);
        stageRepos.saveAndFlush(s2);
        etape(s2, StatutEtape.VALIDEE);

        Stage s3 = stage("Stage trois", e2, StatutStage.EN_ATTENTE);
        // sans entreprise, sans encadrant, sans etape

        assertEquals(3, service.totalStages());

        var parStatut = service.nombreParStatut();
        assertEquals(1L, parStatut.get(StatutStage.EN_COURS));
        assertEquals(1L, parStatut.get(StatutStage.TERMINE));
        assertEquals(1L, parStatut.get(StatutStage.EN_ATTENTE));
        assertEquals(0L, parStatut.get(StatutStage.ANNULE));

        var parEntreprise = service.nombreParEntreprise();
        assertEquals(2L, parEntreprise.get("Alpha"));
        assertEquals(0L, parEntreprise.get("Beta"));
        assertEquals(1L, parEntreprise.get("Non affectée"));

        var parEncadrant = service.nombreParEncadrant();
        assertEquals(1L, parEncadrant.get("Mona Trabelsi"));
        assertEquals(1L, parEncadrant.get("Hedi Zribi"));
        assertEquals(1L, parEncadrant.get("Non affecté"));

        // s1 : 50%, s2 : 100%, s3 : 0% -> moyenne 50%
        assertEquals(50.0, service.progressionMoyenne(), 0.001);
    }

    @Test
    void baseVideDonneDesStatistiquesAZero() {
        assertEquals(0, service.totalStages());
        assertEquals(0.0, service.progressionMoyenne());
        assertTrue(service.nombreParStatut().values().stream().allMatch(v -> v == 0L));
    }
}
