package spring.stage.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import spring.stage.model.Administrateur;
import spring.stage.model.Enseignant;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Role;

// @Transactional : chaque test est annule a la fin, la base reste propre
@SpringBootTest
@Transactional
@WithMockUser(roles = "ADMIN")
class UtilisateurServiceTest {

    @Autowired
    private IUtilisateurService service;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private EntityManager em;

    private Etudiant etudiant(String username, String matricule) {
        return new Etudiant("Ben Ali", "Sami", "sami@test.tn", username, "secret", matricule, "GL");
    }

    // Relit le compte depuis la base, pas depuis la memoire
    private Personne relire(Long id) {
        em.flush();
        em.clear();
        return service.findById(id);
    }

    @Test
    void creerHacheLeMotDePasseEtDonneLeRole() {
        Etudiant e = etudiant("sami", "M001");
        e.setActived(false);
        e.getRoles().add(new Role("ROLE_ADMIN", "envoye par un formulaire falsifie"));

        Personne p = relire(service.creer(e).getId());

        assertTrue(encoder.matches("secret", p.getPassword()));
        assertTrue(p.isActived());
        assertEquals(List.of("ROLE_ETUDIANT"), p.getRoles().stream().map(Role::getRole).toList());
    }

    @Test
    void creerRefuseLesDonneesInvalides() {
        Long id = service.creer(etudiant("sami", "M001")).getId();

        assertThrows(IllegalArgumentException.class, () -> service.creer(etudiant("sami", "M002")));
        assertThrows(IllegalArgumentException.class, () -> service.creer(etudiant("autre", "M001")));

        Etudiant sansMotDePasse = etudiant("autre", "M002");
        sansMotDePasse.setPassword(" ");
        assertThrows(IllegalArgumentException.class, () -> service.creer(sansMotDePasse));

        Etudiant avecId = etudiant("autre", "M002");
        avecId.setId(id);
        assertThrows(IllegalArgumentException.class, () -> service.creer(avecId));

        assertThrows(IllegalArgumentException.class,
                () -> service.creer(new Personne("Nom", "Prenom", "p@test.tn", "personne", "secret")));
    }

    @Test
    void modifierSansMotDePasseConserveAncienRoleEtEtat() {
        Long id = service.creer(etudiant("sami", "M001")).getId();
        service.desactiver(id);
        em.flush();
        em.clear();

        // Objet tel que le formulaire le construit : ni roles, ni etat, mot de passe vide
        Etudiant formulaire = new Etudiant("Trabelsi", "Sami", "new@test.tn", "sami2", "", "M009", "RT");
        formulaire.setId(id);
        service.modifier(formulaire);

        Etudiant p = (Etudiant) relire(id);
        assertEquals("Trabelsi", p.getNom());
        assertEquals("new@test.tn", p.getEmail());
        assertEquals("sami2", p.getUsername());
        assertEquals("M009", p.getMatricule());
        assertEquals("RT", p.getFiliere());
        assertTrue(encoder.matches("secret", p.getPassword()));
        assertEquals(1, p.getRoles().size());
        assertFalse(p.isActived());
    }

    @Test
    void modifierHacheLeNouveauMotDePasse() {
        Long id = service.creer(etudiant("sami", "M001")).getId();
        em.flush();
        em.clear();

        Etudiant formulaire = etudiant("sami", "M001");
        formulaire.setId(id);
        formulaire.setPassword("nouveau");
        service.modifier(formulaire);

        assertTrue(encoder.matches("nouveau", relire(id).getPassword()));
    }

    @Test
    void modifierRefuseUnUsernamePrisOuUnAutreType() {
        service.creer(etudiant("sami", "M001"));
        Long id = service.creer(etudiant("autre", "M002")).getId();

        Etudiant doublon = etudiant("sami", "M002");
        doublon.setId(id);
        assertThrows(IllegalArgumentException.class, () -> service.modifier(doublon));

        Enseignant autreType = new Enseignant("Nom", "Prenom", "p@test.tn", "autre", "", "Info");
        autreType.setId(id);
        assertThrows(IllegalArgumentException.class, () -> service.modifier(autreType));
    }

    @Test
    void desactiverPuisActiver() {
        Long id = service.creer(etudiant("sami", "M001")).getId();

        service.desactiver(id);
        assertFalse(relire(id).isActived());

        service.activer(id);
        assertTrue(relire(id).isActived());

        assertThrows(NoSuchElementException.class, () -> service.desactiver(-1L));
    }

    @Test
    void findByRoleFiltreEtTrieParNom() {
        service.creer(etudiant("sami", "M001"));
        service.creer(new Enseignant("Zribi", "Mona", "z@test.tn", "zribi", "secret", "Info"));
        service.creer(new Enseignant("Ayari", "Hedi", "a@test.tn", "ayari", "secret", "Info"));
        service.creer(new Administrateur("Admin", "Un", "ad@test.tn", "admin1", "secret"));

        assertEquals(List.of("Ayari", "Zribi"),
                service.findByRole("ROLE_ENSEIGNANT").stream().map(Personne::getNom).toList());
        assertEquals(1, service.findByRole("ROLE_ADMIN").size());
    }

    @Test
    @WithMockUser(roles = "ENSEIGNANT")
    void enseignantPeutLireMaisPasModifier() {
        assertTrue(service.findByRole("ROLE_ETUDIANT").isEmpty());

        assertThrows(AccessDeniedException.class, () -> service.creer(etudiant("sami", "M001")));
        assertThrows(AccessDeniedException.class, () -> service.modifier(etudiant("sami", "M001")));
        assertThrows(AccessDeniedException.class, () -> service.desactiver(1L));
        assertThrows(AccessDeniedException.class, () -> service.activer(1L));
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantNAccedePasAuxComptes() {
        assertThrows(AccessDeniedException.class, () -> service.findById(1L));
        assertThrows(AccessDeniedException.class, () -> service.findByRole("ROLE_ADMIN"));
    }
}
