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
import spring.stage.model.Livrable;
import spring.stage.model.Stage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.LivrableRepository;
import spring.stage.repository.StageRepository;

@SpringBootTest
@Transactional
@WithMockUser(roles = { "ADMIN", "ENSEIGNANT", "ETUDIANT" })
class LivrableServiceTest {

    @Autowired
    private ILivrableService service;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private LivrableRepository livrableRepos;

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

    // Les colonnes @Temporal(DATE) ne conservent que le jour
    private long jour(Date date) {
        GregorianCalendar calendrier = new GregorianCalendar();
        calendrier.setTime(date);
        calendrier.set(GregorianCalendar.HOUR_OF_DAY, 0);
        calendrier.set(GregorianCalendar.MINUTE, 0);
        calendrier.set(GregorianCalendar.SECOND, 0);
        calendrier.set(GregorianCalendar.MILLISECOND, 0);
        return calendrier.getTimeInMillis();
    }

    private Livrable livrable(String titre, String lien) {
        return new Livrable(titre, "description", lien, null);
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    @Test
    void ajouterRenseigneStageEtDateDeDepot() {
        Livrable cree = service.ajouter(stageId,
                livrable("Rapport final", "https://exemple.tn/rapport.pdf"));

        assertNotNull(cree.getId());
        assertNotNull(cree.getDateDepot());
        viderCache();

        Livrable relu = service.findById(cree.getId());
        assertEquals("Rapport final", relu.getTitre());
        assertEquals("description", relu.getDescription());
        assertEquals("https://exemple.tn/rapport.pdf", relu.getLien());
        assertEquals(stageId, relu.getStage().getId());
        assertNotNull(relu.getDateDepot());
    }

    @Test
    void listerParStageTrieDuPlusRecentAuPlusAncien() {
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        Stage autre = stageRepos.findById(autreStageId).orElseThrow();

        Livrable ancien = livrable("Ancien", "https://exemple.tn/ancien");
        ancien.setDateDepot(date(2026, 1, 10));
        ancien.setStage(stage);
        ancien = livrableRepos.saveAndFlush(ancien);

        Livrable recent = livrable("Recent", "https://exemple.tn/recent");
        recent.setDateDepot(date(2026, 3, 10));
        recent.setStage(stage);
        recent = livrableRepos.saveAndFlush(recent);

        Livrable autreStage = livrable("Autre stage", "https://exemple.tn/autre");
        autreStage.setDateDepot(date(2026, 2, 10));
        autreStage.setStage(autre);
        livrableRepos.saveAndFlush(autreStage);
        viderCache();

        assertEquals(List.of("Recent", "Ancien"),
                service.findByStage(stageId).stream().map(Livrable::getTitre).toList());
    }

    @Test
    void ajouterEtModifierRefusentLesChampsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, null));

        Livrable avecId = livrable("Titre", "https://exemple.tn/x");
        avecId.setId(99L);
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, avecId));

        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, livrable("  ", "https://exemple.tn/x")));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, livrable("Titre", null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, livrable("Titre", "ftp://exemple.tn/x")));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, livrable("Titre", "javascript:alert(1)")));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, livrable("Titre", "http://")));
        assertThrows(NoSuchElementException.class,
                () -> service.ajouter(-1L, livrable("Titre", "https://exemple.tn/x")));

        Livrable cree = service.ajouter(stageId, livrable("Titre", "https://exemple.tn/x"));
        assertThrows(IllegalArgumentException.class, () -> service.modifier(cree.getId(), null));
        assertThrows(IllegalArgumentException.class,
                () -> service.modifier(cree.getId(), livrable("Titre", "javascript:alert(1)")));
        assertThrows(NoSuchElementException.class,
                () -> service.modifier(-1L, livrable("Titre", "https://exemple.tn/x")));
        assertThrows(NoSuchElementException.class, () -> service.findById(-1L));
        assertThrows(NoSuchElementException.class, () -> service.findByStage(-1L));
    }

    @Test
    void modifierNeChangeQueTitreDescriptionEtLien() {
        Livrable cree = service.ajouter(stageId, livrable("Rapport v1", "https://exemple.tn/v1"));
        Date dateDepot = cree.getDateDepot();
        viderCache();

        Livrable formulaire = new Livrable("Rapport v2", "Nouvelle description", "http://exemple.tn/v2", null);
        formulaire.setId(cree.getId());
        service.modifier(cree.getId(), formulaire);
        viderCache();

        Livrable relu = service.findById(cree.getId());
        assertEquals("Rapport v2", relu.getTitre());
        assertEquals("Nouvelle description", relu.getDescription());
        assertEquals("http://exemple.tn/v2", relu.getLien());
        assertEquals(stageId, relu.getStage().getId());
        assertEquals(jour(dateDepot), relu.getDateDepot().getTime());
    }

    @Test
    void supprimerRetireLeLivrable() {
        Livrable cree = service.ajouter(stageId, livrable("A supprimer", "https://exemple.tn/x"));
        viderCache();

        service.supprimer(cree.getId());
        viderCache();

        assertTrue(service.findByStage(stageId).isEmpty());
        assertThrows(NoSuchElementException.class, () -> service.findById(cree.getId()));
        assertThrows(NoSuchElementException.class, () -> service.supprimer(cree.getId()));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantGereLesLivrablesDeSonStage() {
        Livrable cree = service.ajouter(stageId, livrable("Rapport", "https://exemple.tn/rapport"));
        service.modifier(cree.getId(), livrable("Rapport v2", "https://exemple.tn/rapport-v2"));
        viderCache();

        assertEquals(1, service.findByStage(stageId).size());
        assertEquals("Rapport v2", service.findById(cree.getId()).getTitre());

        service.supprimer(cree.getId());
        viderCache();
        assertTrue(service.findByStage(stageId).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantConsulteMaisNeGerePasLesLivrables() {
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        Livrable existant = livrable("Rapport", "https://exemple.tn/rapport");
        existant.setStage(stage);
        existant = livrableRepos.saveAndFlush(existant);
        Long id = existant.getId();

        assertEquals(1, service.findByStage(stageId).size());
        assertEquals(id, service.findById(id).getId());

        assertThrows(AccessDeniedException.class,
                () -> service.ajouter(stageId, livrable("Interdit", "https://exemple.tn/x")));
        assertThrows(AccessDeniedException.class,
                () -> service.modifier(id, livrable("Interdit", "https://exemple.tn/x")));
        assertThrows(AccessDeniedException.class, () -> service.supprimer(id));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminNeDeposePasDeLivrable() {
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        Livrable existant = livrable("Rapport", "https://exemple.tn/rapport");
        existant.setStage(stage);
        existant = livrableRepos.saveAndFlush(existant);
        Long id = existant.getId();

        assertThrows(AccessDeniedException.class,
                () -> service.ajouter(stageId, livrable("Interdit", "https://exemple.tn/x")));
        assertThrows(AccessDeniedException.class,
                () -> service.modifier(id, livrable("Interdit", "https://exemple.tn/x")));
        assertThrows(AccessDeniedException.class, () -> service.supprimer(id));
    }
}
