package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.GregorianCalendar;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.StageRepository;

@SpringBootTest
@Transactional
@WithMockUser(roles = "ADMIN")
class AffectationServiceTest {

    @Autowired
    private IAffectationService service;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EntityManager em;

    private Stage stage(String sujet, Etudiant etudiant, int mois) {
        return stageRepos.save(new Stage(sujet,
                new GregorianCalendar(2026, mois - 1, 1).getTime(),
                new GregorianCalendar(2026, mois + 3, 30).getTime(),
                "2025/2026", etudiant));
    }

    @Test
    void listerLesStagesNonAffectesEtAffecterUnEnseignant() {
        Etudiant etudiant = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn",
                "sami", "hash", "M001", "GL"));
        Enseignant enseignant = enseignantRepos.save(new Enseignant("Trabelsi", "Mona",
                "mona@test.tn", "mona", "hash", "Informatique"));
        Stage s1 = stage("Sujet un", etudiant, 2);
        Stage s2 = stage("Sujet deux", etudiant, 4);
        s2.setEncadrant(enseignant);
        stageRepos.saveAndFlush(s2);
        em.clear();

        List<Stage> nonAffectes = service.findNonAffectes();
        assertTrue(nonAffectes.stream().anyMatch(s -> s.getId().equals(s1.getId())));
        assertTrue(nonAffectes.stream().noneMatch(s -> s.getId().equals(s2.getId())));

        Stage affecte = service.affecter(s1.getId(), enseignant.getId());
        assertEquals(enseignant.getId(), affecte.getEncadrant().getId());
        em.flush();
        em.clear();

        assertEquals(enseignant.getId(), service.findById(s1.getId()).getEncadrant().getId());
        assertTrue(service.findNonAffectes().isEmpty());
    }

    @Test
    void affecterRefuseIdsInconnusOuManquants() {
        assertThrows(IllegalArgumentException.class, () -> service.affecter(null, 1L));
        assertThrows(IllegalArgumentException.class, () -> service.affecter(1L, null));
        assertThrows(NoSuchElementException.class, () -> service.affecter(-1L, 1L));
        assertThrows(NoSuchElementException.class, () -> service.affecter(1L, -1L));
        assertThrows(NoSuchElementException.class, () -> service.findById(-1L));
    }

    @Test
    void findAllTrieParDateDebutDecroissante() {
        Etudiant etudiant = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn",
                "sami", "hash", "M001", "GL"));
        stage("Ancien", etudiant, 1);
        stage("Recent", etudiant, 6);
        stageRepos.flush();

        List<Stage> stages = service.findAll();
        assertEquals("Recent", stages.get(0).getSujet());
        assertNull(stages.get(stages.size() - 1).getEncadrant());
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void unEnseignantNePeutPasAffecter() {
        assertThrows(AccessDeniedException.class, () -> service.findNonAffectes());
        assertThrows(AccessDeniedException.class, () -> service.affecter(1L, 1L));
    }
}
