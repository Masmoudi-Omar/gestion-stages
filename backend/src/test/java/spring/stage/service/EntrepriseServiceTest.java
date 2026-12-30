package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.GregorianCalendar;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import spring.stage.model.Entreprise;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;

@SpringBootTest
@Transactional
@WithMockUser(roles = "ADMIN")
class EntrepriseServiceTest {

    @Autowired
    private IEntrepriseService service;

    @Autowired
    private spring.stage.repository.EtudiantRepository etudiantRepos;

    @Autowired
    private spring.stage.repository.StageRepository stageRepos;

    @Autowired
    private EntityManager em;

    private Entreprise entreprise(String raisonSociale, String ville) {
        return new Entreprise(raisonSociale, "Rue 1", ville, "Informatique", "contact@test.tn");
    }

    @Test
    void creerModifierEtRechercher() {
        Entreprise creee = service.creer(entreprise("Societe Alpha", "Sfax"));
        em.flush();
        em.clear();

        Entreprise relue = service.findById(creee.getId());
        assertEquals("Societe Alpha", relue.getRaisonSociale());
        assertEquals("Sfax", relue.getVille());

        Entreprise formulaire = entreprise("Alpha Tunisie", "Tunis");
        formulaire.setId(creee.getId());
        service.modifier(formulaire);
        em.flush();
        em.clear();

        assertEquals("Alpha Tunisie", service.findById(creee.getId()).getRaisonSociale());
        assertEquals("Tunis", service.findById(creee.getId()).getVille());

        Page<Entreprise> page = service.rechercher("alpha", 0, 6);
        assertEquals(1, page.getTotalElements());
        assertEquals(creee.getId(), page.getContent().get(0).getId());

        assertTrue(service.rechercher("introuvable", 0, 6).isEmpty());
        assertThrows(NoSuchElementException.class, () -> service.findById(-1L));
    }

    @Test
    void creerRefuseIdEtChampsVides() {
        Entreprise avecId = entreprise("Beta", "Sousse");
        avecId.setId(1L);
        assertThrows(IllegalArgumentException.class, () -> service.creer(avecId));
        assertThrows(IllegalArgumentException.class, () -> service.creer(entreprise(" ", "Sousse")));
        assertThrows(IllegalArgumentException.class, () -> service.creer(entreprise("Beta", null)));
    }

    @Test
    void supprimerRefuseSiUnStageReferenceLEntreprise() {
        Entreprise entreprise = service.creer(entreprise("Gamma", "Sfax"));
        Etudiant etudiant = etudiantRepos.save(new Etudiant("Ben Ali", "Sami", "sami@test.tn",
                "sami", "hash", "M001", "GL"));
        Stage stage = new Stage("Stage de fin d'etudes",
                new GregorianCalendar(2026, 1, 1).getTime(),
                new GregorianCalendar(2026, 5, 30).getTime(), "2025/2026", etudiant);
        stage.setEntreprise(entreprise);
        stageRepos.saveAndFlush(stage);
        em.clear();

        assertThrows(IllegalArgumentException.class, () -> service.supprimer(entreprise.getId()));
        assertEquals(1, stageRepos.countByEntreprise(entreprise));
    }

    @Test
    void supprimerUneEntrepriseNonReferencee() {
        Entreprise entreprise = service.creer(entreprise("Delta", "Sfax"));
        service.supprimer(entreprise.getId());
        em.flush();
        em.clear();
        assertThrows(NoSuchElementException.class, () -> service.findById(entreprise.getId()));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void unEtudiantNeGerePasLesEntreprises() {
        assertThrows(AccessDeniedException.class, () -> service.creer(entreprise("Epsilon", "Sfax")));
        assertThrows(AccessDeniedException.class, () -> service.rechercher("", 0, 6));
    }
}
