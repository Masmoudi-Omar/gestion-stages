package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import spring.stage.model.Etudiant;
import spring.stage.model.Reunion;
import spring.stage.model.Stage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.ReunionRepository;
import spring.stage.repository.StageRepository;

@SpringBootTest
@Transactional
@WithMockUser(roles = { "ADMIN", "ENSEIGNANT", "ETUDIANT" })
class ReunionServiceTest {

    @Autowired
    private IReunionService service;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private ReunionRepository reunionRepos;

    @Autowired
    private EntityManager em;

    private Long stageId;
    private Long autreStageId;

    @BeforeEach
    void creerDonnees() {
        Etudiant sami = etudiantRepos.save(
                new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", "hash", "M001", "GL"));
        Enseignant mona = enseignantRepos.save(
                new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", "hash", "Informatique"));
        Stage stage = new Stage("Stage Alpha", date(2026, 2, 1), date(2026, 6, 30), "2025/2026", sami);
        stage.setEncadrant(mona);
        stageId = stageRepos.saveAndFlush(stage).getId();
        Stage autre = new Stage("Stage Beta", date(2025, 2, 1), date(2025, 6, 30), "2024/2025", sami);
        autreStageId = stageRepos.saveAndFlush(autre).getId();
    }

    private Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    private Reunion reunion(Date date, String modalite, String compteRendu, Stage stage) {
        return new Reunion(date, modalite, compteRendu, stage);
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    @Test
    void ajouterPuisListerParDateDecroissante() {
        Reunion r1 = service.ajouter(stageId, reunion(date(2026, 3, 1), "presentiel", "Premier point", null));
        Reunion r2 = service.ajouter(stageId, reunion(date(2026, 5, 1), "visioconference", "Deuxieme point", null));
        Reunion r3 = service.ajouter(stageId, reunion(date(2026, 4, 1), null, null, null));
        service.ajouter(autreStageId, reunion(date(2026, 6, 1), "presentiel", "Autre stage", null));

        assertNotNull(r1.getId());
        viderCache();

        List<Reunion> reunions = service.findByStage(stageId);
        assertEquals(List.of(r2.getId(), r3.getId(), r1.getId()),
                reunions.stream().map(Reunion::getId).toList());

        Reunion relue = service.findById(r2.getId());
        assertEquals(date(2026, 5, 1).getTime(), relue.getDateReunion().getTime());
        assertEquals("visioconference", relue.getModalite());
        assertEquals("Deuxieme point", relue.getCompteRendu());
        assertEquals(stageId, relue.getStage().getId());
        assertEquals(1, service.findByStage(autreStageId).size());
    }

    @Test
    void modifierNeChangeQueDateModaliteEtCompteRendu() {
        Reunion creee = service.ajouter(stageId, reunion(date(2026, 3, 1), "presentiel", "avant", null));
        viderCache();

        Reunion formulaire = reunion(date(2026, 4, 15), "visioconference", "apres", null);
        formulaire.setId(creee.getId());
        Reunion modifiee = service.modifier(creee.getId(), formulaire);

        assertEquals(creee.getId(), modifiee.getId());
        viderCache();

        Reunion relue = service.findById(creee.getId());
        assertEquals(date(2026, 4, 15).getTime(), relue.getDateReunion().getTime());
        assertEquals("visioconference", relue.getModalite());
        assertEquals("apres", relue.getCompteRendu());
        assertEquals(stageId, relue.getStage().getId());
    }

    @Test
    void supprimerRetireLaReunion() {
        Reunion creee = service.ajouter(stageId, reunion(date(2026, 3, 1), "presentiel", "a supprimer", null));
        viderCache();

        service.supprimer(creee.getId());
        viderCache();

        assertTrue(service.findByStage(stageId).isEmpty());
        assertThrows(NoSuchElementException.class, () -> service.findById(creee.getId()));
        assertThrows(NoSuchElementException.class, () -> service.supprimer(creee.getId()));
    }

    @Test
    void ajouterEtModifierRefusentLesDonneesInvalides() {
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, null));

        Reunion avecId = reunion(date(2026, 3, 1), "presentiel", "x", null);
        avecId.setId(99L);
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, avecId));

        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, reunion(null, "presentiel", "sans date", null)));
        assertThrows(NoSuchElementException.class,
                () -> service.ajouter(-1L, reunion(date(2026, 3, 1), "presentiel", "x", null)));

        Reunion creee = service.ajouter(stageId, reunion(date(2026, 3, 1), "presentiel", "x", null));
        assertThrows(IllegalArgumentException.class, () -> service.modifier(creee.getId(), null));
        assertThrows(IllegalArgumentException.class,
                () -> service.modifier(creee.getId(), reunion(null, "presentiel", "x", null)));
        assertThrows(NoSuchElementException.class,
                () -> service.modifier(-1L, reunion(date(2026, 3, 1), "presentiel", "x", null)));
        assertThrows(NoSuchElementException.class, () -> service.findById(-1L));
        assertThrows(NoSuchElementException.class, () -> service.findByStage(-1L));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantConsulteMaisNeGerePasLesReunions() {
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        Reunion reunion = reunionRepos.saveAndFlush(
                reunion(date(2026, 3, 1), "presentiel", "deja la", stage));

        assertEquals(1, service.findByStage(stageId).size());
        assertEquals(reunion.getId(), service.findById(reunion.getId()).getId());

        assertThrows(AccessDeniedException.class,
                () -> service.ajouter(stageId, reunion(date(2026, 4, 1), "presentiel", "x", null)));
        assertThrows(AccessDeniedException.class,
                () -> service.modifier(reunion.getId(), reunion(date(2026, 4, 1), "presentiel", "x", null)));
        assertThrows(AccessDeniedException.class, () -> service.supprimer(reunion.getId()));
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantGereLesReunions() {
        Reunion creee = service.ajouter(stageId, reunion(date(2026, 3, 1), "presentiel", "creee", null));
        service.modifier(creee.getId(), reunion(date(2026, 3, 2), "visioconference", "modifiee", null));
        viderCache();

        Reunion relue = service.findById(creee.getId());
        assertEquals("modifiee", relue.getCompteRendu());
        service.supprimer(creee.getId());
        assertTrue(service.findByStage(stageId).isEmpty());
    }
}
