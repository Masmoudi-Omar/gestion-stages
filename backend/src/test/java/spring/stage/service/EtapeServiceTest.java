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
 * Regles metier de IEtapeService : cycle de vie d'une etape et statut du stage
 * qui en decoule.
 */
@SpringBootTest
@Transactional
@WithMockUser(roles = { "ADMIN", "ENSEIGNANT", "ETUDIANT" })
class EtapeServiceTest {

    @Autowired
    private IEtapeService etapeService;

    @Autowired
    private IStageService stageService;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private EntityManager em;

    private Stage stage;

    @BeforeEach
    void creerStageEtSesEtapes() {
        // Fixtures posees par les repositories : @BeforeEach doit aussi fonctionner
        // quand le test s'execute avec un seul role (tests de securite).
        Etudiant sami = etudiantRepos.save(
                new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", "hash", "M001", "GL"));
        Enseignant mona = enseignantRepos.save(
                new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", "hash", "Informatique"));
        Entreprise acme = entrepriseRepos.save(
                new Entreprise("ACME", "Rue 1", "Sfax", "Informatique", "contact@acme.tn"));

        stage = new Stage("Stage Alpha", date(2026, 2, 1), date(2026, 6, 30), "2025/2026", sami);
        stage.setEncadrant(mona);
        stage.setEntreprise(acme);
        stage = stageRepos.saveAndFlush(stage);

        int ordre = 1;
        for (String libelle : EtapeServiceImpl.ETAPES_PAR_DEFAUT)
            etapeRepos.save(new Etape(libelle, ordre++, null, stage));
        em.flush();
        em.clear();
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    private List<Etape> etapes() {
        return etapeService.findByStage(stage.getId());
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    private StatutStage statutDuStage() {
        viderCache();
        return stageService.findById(stage.getId()).getStatut();
    }

    @Test
    void cycleCompletSoumissionValidationRejetEtStatutDuStage() {
        List<Etape> etapes = etapes();
        assertEquals(StatutStage.EN_ATTENTE, statutDuStage());

        // 1. L'etudiant soumet : l'etape passe SOUMISE, le stage demarre (EN_COURS)
        Etape premiere = etapeService.soumettre(etapes.get(0).getId());
        assertEquals(StatutEtape.SOUMISE, premiere.getStatut());
        assertEquals(StatutStage.EN_COURS, statutDuStage());

        // 2. L'encadrant valide : VALIDEE + date de validation
        Etape validee = etapeService.valider(etapes.get(0).getId());
        assertEquals(StatutEtape.VALIDEE, validee.getStatut());
        assertNotNull(validee.getDateValidation());

        // 3. Une etape rejetee peut etre soumise a nouveau puis validee
        etapeService.soumettre(etapes.get(1).getId());
        Etape rejetee = etapeService.rejeter(etapes.get(1).getId());
        assertEquals(StatutEtape.REJETEE, rejetee.getStatut());
        assertNull(rejetee.getDateValidation());
        assertEquals(StatutStage.EN_COURS, statutDuStage());

        etapeService.soumettre(etapes.get(1).getId());
        etapeService.valider(etapes.get(1).getId());
        assertEquals(40, stageService.calculerProgression(stage.getId()));

        // 4. Toutes les etapes validees : le stage devient TERMINE (100 %)
        for (int i = 2; i < etapes.size(); i++) {
            etapeService.soumettre(etapes.get(i).getId());
            etapeService.valider(etapes.get(i).getId());
        }
        assertEquals(StatutStage.TERMINE, statutDuStage());
        assertEquals(100, stageService.calculerProgression(stage.getId()));
        assertTrue(etapes().stream().allMatch(e -> e.getStatut() == StatutEtape.VALIDEE
                && e.getDateValidation() != null));
    }

    @Test
    void transitionsInterditesLeventIllegalStateException() {
        List<Etape> etapes = etapes();
        Long premiere = etapes.get(0).getId();
        Long deuxieme = etapes.get(1).getId();

        // Valider ou rejeter une etape jamais soumise
        assertThrows(IllegalStateException.class, () -> etapeService.valider(premiere));
        assertThrows(IllegalStateException.class, () -> etapeService.rejeter(premiere));

        etapeService.soumettre(premiere);
        // Soumettre deux fois de suite
        assertThrows(IllegalStateException.class, () -> etapeService.soumettre(premiere));

        etapeService.valider(premiere);
        // Soumettre ou rejeter une etape deja validee
        assertThrows(IllegalStateException.class, () -> etapeService.soumettre(premiere));
        assertThrows(IllegalStateException.class, () -> etapeService.valider(premiere));
        assertThrows(IllegalStateException.class, () -> etapeService.rejeter(premiere));

        etapeService.soumettre(deuxieme);
        etapeService.rejeter(deuxieme);
        // Rejeter deux fois de suite
        assertThrows(IllegalStateException.class, () -> etapeService.rejeter(deuxieme));
    }

    @Test
    void unEtudiantNAPasDeuxStagesEN_COURS() {
        // Un deuxieme stage EN_ATTENTE pour le meme etudiant
        Stage deuxiemeStage = new Stage("Stage Beta", date(2026, 2, 1), date(2026, 6, 30), "2025/2026",
                stage.getEtudiant());
        deuxiemeStage = stageRepos.saveAndFlush(deuxiemeStage);
        Etape etapeBeta = etapeRepos.saveAndFlush(
                new Etape("Premiere etape", 1, null, deuxiemeStage));

        etapeService.soumettre(etapes().get(0).getId());
        assertEquals(StatutStage.EN_COURS, statutDuStage());

        Long idEtapeBeta = etapeBeta.getId();
        // Le deuxieme stage ne peut pas demarrer tant que le premier est EN_COURS
        assertThrows(IllegalStateException.class, () -> etapeService.soumettre(idEtapeBeta));
    }

    @Test
    void unStageClosOuAnnuleNeChangePlus() {
        List<Etape> etapes = etapes();
        etapeService.soumettre(etapes.get(0).getId());
        stageService.changerStatut(stage.getId(), StatutStage.ANNULE);
        viderCache();

        Long premiere = etapes.get(0).getId();
        Long deuxieme = etapes.get(1).getId();
        assertThrows(IllegalStateException.class, () -> etapeService.valider(premiere));
        assertThrows(IllegalStateException.class, () -> etapeService.rejeter(premiere));
        assertThrows(IllegalStateException.class, () -> etapeService.soumettre(deuxieme));
    }

    @Test
    void idsInconnusLeventNoSuchElementException() {
        assertThrows(NoSuchElementException.class, () -> etapeService.findById(-1L));
        assertThrows(NoSuchElementException.class, () -> etapeService.findByStage(-1L));
        assertThrows(NoSuchElementException.class, () -> etapeService.soumettre(-1L));
        assertThrows(NoSuchElementException.class, () -> etapeService.valider(-1L));
        assertThrows(NoSuchElementException.class, () -> etapeService.rejeter(-1L));
    }

    @Test
    void genererEtapesRefuseUnStageNonEnregistreOuDejaPourvu() {
        assertThrows(IllegalArgumentException.class,
                () -> etapeService.genererEtapes(new Stage()));

        Stage dejaPourvu = stageService.findById(stage.getId());
        assertThrows(IllegalStateException.class, () -> etapeService.genererEtapes(dejaPourvu));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantSoumetMaisNeValidePas() {
        Long premiere = etapes().get(0).getId();

        assertEquals(StatutEtape.SOUMISE, etapeService.soumettre(premiere).getStatut());

        assertThrows(AccessDeniedException.class, () -> etapeService.valider(premiere));
        assertThrows(AccessDeniedException.class, () -> etapeService.rejeter(premiere));
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantValideEtRejetteMaisNeSoumetPas() {
        Long premiere = etapes().get(0).getId();

        // Le role enseignant passe la securite ; c'est la regle metier qui refuse
        assertThrows(IllegalStateException.class, () -> etapeService.valider(premiere));
        assertThrows(AccessDeniedException.class, () -> etapeService.soumettre(premiere));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminNeSoumetNiNeValideUneEtape() {
        Long premiere = etapes().get(0).getId();

        assertThrows(AccessDeniedException.class, () -> etapeService.soumettre(premiere));
        assertThrows(AccessDeniedException.class, () -> etapeService.valider(premiere));
        assertThrows(AccessDeniedException.class, () -> etapeService.rejeter(premiere));
    }
}
