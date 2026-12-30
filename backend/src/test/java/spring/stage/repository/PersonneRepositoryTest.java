package spring.stage.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import jakarta.validation.ConstraintViolationException;

import spring.stage.model.Administrateur;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Role;

class PersonneRepositoryTest extends RepositoryTest {

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private AdministrateurRepository administrateurRepos;

    @Autowired
    private RoleRepository roleRepos;

    @Test
    void unSeulRepositoryPourTouteLaHierarchie() {
        Long idEtudiant = personneRepos.save(nouvelEtudiant("sami", "M001")).getId();
        Long idEnseignant = personneRepos.save(nouvelEnseignant("mona")).getId();
        Long idAdmin = personneRepos.save(
                new Administrateur("Admin", "Un", "admin@test.tn", "admin", "hash")).getId();
        viderCache();

        Etudiant etudiant = assertInstanceOf(Etudiant.class, personneRepos.findById(idEtudiant).get());
        assertEquals("M001", etudiant.getMatricule());
        assertEquals("GL", etudiant.getFiliere());
        assertTrue(etudiant.isActived());

        // Chaque repository specialise ne voit que son type
        assertEquals("Informatique", enseignantRepos.findById(idEnseignant).get().getDepartement());
        assertTrue(administrateurRepos.findById(idAdmin).isPresent());
        assertTrue(etudiantRepos.findById(idEnseignant).isEmpty());
    }

    @Test
    void findByUsername() {
        personneRepos.save(nouvelEtudiant("sami", "M001"));
        viderCache();

        assertEquals("M001", ((Etudiant) personneRepos.findByUsername("sami").get()).getMatricule());
        assertTrue(personneRepos.findByUsername("inconnu").isEmpty());
    }

    @Test
    void rolesEnregistresDansLaTableDeJointure() {
        Role role = roleRepos.save(new Role("ROLE_ETUDIANT", "Etudiant stagiaire"));
        Personne sami = nouvelEtudiant("sami", "M001");
        sami.getRoles().add(role);
        personneRepos.save(sami);
        personneRepos.save(nouvelEtudiant("sansRole", "M002"));
        viderCache();

        assertEquals("Etudiant stagiaire", roleRepos.findById("ROLE_ETUDIANT").get().getDescription());
        List<Personne> trouves = personneRepos.findByRolesRoleOrderByNomAsc("ROLE_ETUDIANT");
        assertEquals(List.of("sami"), trouves.stream().map(Personne::getUsername).toList());
    }

    @Test
    void usernameUnique() {
        personneRepos.saveAndFlush(nouvelEtudiant("sami", "M001"));

        assertThrows(DataIntegrityViolationException.class,
                () -> personneRepos.saveAndFlush(nouvelEnseignant("sami")));
    }

    @Test
    void matriculeUnique() {
        personneRepos.saveAndFlush(nouvelEtudiant("sami", "M001"));

        assertEquals("sami", etudiantRepos.findByMatricule("M001").get().getUsername());
        assertThrows(DataIntegrityViolationException.class,
                () -> personneRepos.saveAndFlush(nouvelEtudiant("autre", "M001")));
    }

    @Test
    void contraintesDeValidationAppliquees() {
        Etudiant etudiant = nouvelEtudiant("sami", "M001");
        etudiant.setEmail("pas-un-email");

        assertThrows(ConstraintViolationException.class, () -> personneRepos.saveAndFlush(etudiant));
    }

    @Test
    void recherchePagineeSansTenirCompteDeLaCasse() {
        for (int i = 1; i <= 7; i++)
            etudiantRepos.save(nouvelEtudiant("etud" + i, "M00" + i));
        enseignantRepos.save(nouvelEnseignant("mona"));
        viderCache();

        Page<Etudiant> page = etudiantRepos.findByNomLikeIgnoreCase("%BEN%", PageRequest.of(1, 5));
        assertEquals(7, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals(2, page.getContent().size());
        assertEquals(1, enseignantRepos.findByNomLikeIgnoreCase("%trab%", PageRequest.of(0, 5)).getTotalElements());
    }
}
