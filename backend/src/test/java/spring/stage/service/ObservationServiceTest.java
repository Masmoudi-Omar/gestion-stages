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
import spring.stage.model.Observation;
import spring.stage.model.Stage;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.ObservationRepository;
import spring.stage.repository.StageRepository;

@SpringBootTest
@Transactional
@WithMockUser(roles = { "ADMIN", "ENSEIGNANT", "ETUDIANT" })
class ObservationServiceTest {

    @Autowired
    private IObservationService service;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private ObservationRepository observationRepos;

    @Autowired
    private EntityManager em;

    private Long stageId;
    private Long monaId;
    private Long hediId;
    private Long etudiantId;

    @BeforeEach
    void creerDonnees() {
        Etudiant sami = etudiantRepos.save(
                new Etudiant("Ben Ali", "Sami", "sami@test.tn", "sami", "hash", "M001", "GL"));
        Enseignant mona = enseignantRepos.save(
                new Enseignant("Trabelsi", "Mona", "mona@test.tn", "mona", "hash", "Informatique"));
        Enseignant hedi = enseignantRepos.save(
                new Enseignant("Ayari", "Hedi", "hedi@test.tn", "hedi", "hash", "Informatique"));
        Stage stage = new Stage("Stage Alpha", date(2026, 2, 1), date(2026, 6, 30), "2025/2026", sami);
        stage.setEncadrant(mona);
        stageId = stageRepos.saveAndFlush(stage).getId();
        etudiantId = sami.getId();
        monaId = mona.getId();
        hediId = hedi.getId();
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

    private Observation observation(String contenu, String type) {
        return new Observation(contenu, type, null, null);
    }

    private void viderCache() {
        em.flush();
        em.clear();
    }

    @Test
    void ajouterRenseigneStageAuteurTypeEtDate() {
        Observation creee = service.ajouter(stageId, monaId, observation("Bon rythme de travail", null));

        assertNotNull(creee.getId());
        assertEquals("observation", creee.getType());
        assertNotNull(creee.getDateCreation());
        viderCache();

        Observation relue = service.findById(creee.getId());
        assertEquals("Bon rythme de travail", relue.getContenu());
        assertEquals("observation", relue.getType());
        assertEquals(stageId, relue.getStage().getId());
        assertEquals(monaId, relue.getAuteur().getId());

        Observation recommandation = service.ajouter(stageId, monaId,
                observation("Ajouter des tests unitaires", "recommandation"));
        viderCache();
        assertEquals("recommandation", service.findById(recommandation.getId()).getType());
    }

    @Test
    void ajouterRefuseLesDonneesInvalides() {
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, monaId, null));

        Observation avecId = observation("texte", null);
        avecId.setId(99L);
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(stageId, monaId, avecId));

        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, monaId, observation("   ", null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouter(stageId, monaId, observation(null, null)));

        assertThrows(NoSuchElementException.class,
                () -> service.ajouter(-1L, monaId, observation("texte", null)));
        assertThrows(NoSuchElementException.class,
                () -> service.ajouter(stageId, -1L, observation("texte", null)));
        // Un etudiant n'est pas un auteur valide
        assertThrows(NoSuchElementException.class,
                () -> service.ajouter(stageId, etudiantId, observation("texte", null)));
    }

    @Test
    void listerParStageTrieDuPlusRecentAuPlusAncien() {
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        Enseignant mona = enseignantRepos.findById(monaId).orElseThrow();

        Observation ancienne = observation("ancienne", "observation");
        ancienne.setDateCreation(date(2026, 1, 10));
        ancienne.setStage(stage);
        ancienne.setAuteur(mona);
        ancienne = observationRepos.saveAndFlush(ancienne);

        Observation recente = observation("recente", "recommandation");
        recente.setDateCreation(date(2026, 3, 10));
        recente.setStage(stage);
        recente.setAuteur(mona);
        recente = observationRepos.saveAndFlush(recente);
        viderCache();

        List<Observation> observations = service.findByStage(stageId);
        assertEquals(List.of("recente", "ancienne"),
                observations.stream().map(Observation::getContenu).toList());
        assertEquals(recente.getId(), observations.get(0).getId());
        assertEquals(ancienne.getId(), observations.get(1).getId());
    }

    @Test
    void listerParAuteurFiltreSurLEnseignant() {
        service.ajouter(stageId, monaId, observation("Mona 1", null));
        service.ajouter(stageId, monaId, observation("Mona 2", null));
        service.ajouter(stageId, hediId, observation("Hedi 1", null));
        viderCache();

        List<Observation> deMona = service.findByAuteur(monaId);
        assertEquals(2, deMona.size());
        assertTrue(deMona.stream().allMatch(o -> o.getAuteur().getId().equals(monaId)));
        assertEquals(1, service.findByAuteur(hediId).size());

        assertThrows(NoSuchElementException.class, () -> service.findByAuteur(-1L));
    }

    @Test
    void modifierNeChangeQueContenuEtType() {
        Observation creee = service.ajouter(stageId, monaId, observation("Premier jet", null));
        Date dateCreation = creee.getDateCreation();
        viderCache();

        Observation formulaire = observation("Version corrigee", "recommandation");
        formulaire.setId(creee.getId());
        service.modifier(creee.getId(), formulaire);
        viderCache();

        Observation relue = service.findById(creee.getId());
        assertEquals("Version corrigee", relue.getContenu());
        assertEquals("recommandation", relue.getType());
        assertEquals(monaId, relue.getAuteur().getId());
        assertEquals(stageId, relue.getStage().getId());
        assertEquals(jour(dateCreation), relue.getDateCreation().getTime());
    }

    @Test
    void modifierEtSupprimerRefusesSurUnStageClos() {
        Observation creee = service.ajouter(stageId, monaId, observation("Sur un stage qui se termine", null));
        Stage stage = stageRepos.findById(stageId).orElseThrow();
        stage.setStatut(StatutStage.TERMINE);
        stageRepos.saveAndFlush(stage);

        assertThrows(IllegalStateException.class,
                () -> service.modifier(creee.getId(), observation("modifiee", null)));
        assertThrows(IllegalStateException.class, () -> service.supprimer(creee.getId()));
    }

    @Test
    void supprimerRetireLObservation() {
        Observation creee = service.ajouter(stageId, monaId, observation("A supprimer", null));
        viderCache();

        service.supprimer(creee.getId());
        viderCache();

        assertTrue(service.findByStage(stageId).isEmpty());
        assertThrows(NoSuchElementException.class, () -> service.findById(creee.getId()));
        assertThrows(NoSuchElementException.class, () -> service.supprimer(creee.getId()));
        assertThrows(NoSuchElementException.class,
                () -> service.modifier(-1L, observation("x", null)));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantConsulteMaisNEcritPasLesObservations() {
        Observation existante = new Observation("Observation de l'enseignant", "observation", null, null);
        existante.setStage(stageRepos.findById(stageId).orElseThrow());
        existante.setAuteur(enseignantRepos.findById(monaId).orElseThrow());
        existante = observationRepos.saveAndFlush(existante);
        Long existanteId = existante.getId();

        assertEquals(1, service.findByStage(stageId).size());
        assertEquals(existanteId, service.findById(existanteId).getId());

        assertThrows(AccessDeniedException.class,
                () -> service.ajouter(stageId, monaId, observation("interdit", null)));
        assertThrows(AccessDeniedException.class,
                () -> service.modifier(existanteId, observation("interdit", null)));
        assertThrows(AccessDeniedException.class, () -> service.supprimer(existanteId));
        assertThrows(AccessDeniedException.class, () -> service.findByAuteur(monaId));
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantEcritEtGereLesObservations() {
        Observation creee = service.ajouter(stageId, monaId, observation("Observation enseignant", null));
        service.modifier(creee.getId(), observation("Observation modifiee", "recommandation"));
        viderCache();

        assertEquals("Observation modifiee", service.findById(creee.getId()).getContenu());
        assertEquals(1, service.findByAuteur(monaId).size());
        service.supprimer(creee.getId());
        assertTrue(service.findByStage(stageId).isEmpty());
    }
}
