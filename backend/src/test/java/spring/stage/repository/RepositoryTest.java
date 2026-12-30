package spring.stage.repository;

import java.util.Date;
import java.util.GregorianCalendar;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;

import jakarta.persistence.EntityManager;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.model.StatutStage;

/**
 * Base commune des tests de persistance.
 *
 * @DataJpaTest charge seulement la couche JPA et annule chaque test a la fin.
 * Replace.NONE : on teste sur PostgreSQL, la vraie base du projet.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
abstract class RepositoryTest {

    @Autowired
    protected EntityManager em;

    // Ecrit en base et vide la memoire : la lecture suivante vient vraiment de la base
    protected void viderCache() {
        em.flush();
        em.clear();
    }

    protected Date date(int annee, int mois, int jour) {
        return new GregorianCalendar(annee, mois - 1, jour).getTime();
    }

    protected Etudiant nouvelEtudiant(String username, String matricule) {
        return new Etudiant("Ben Ali", "Sami", username + "@test.tn", username, "hash", matricule, "GL");
    }

    protected Enseignant nouvelEnseignant(String username) {
        return new Enseignant("Trabelsi", "Mona", username + "@test.tn", username, "hash", "Informatique");
    }

    protected Entreprise nouvelleEntreprise(String raisonSociale) {
        return new Entreprise(raisonSociale, "Rue 1", "Sfax", "Informatique", "contact@test.tn");
    }

    protected Stage nouveauStage(String sujet, int annee, StatutStage statut, Etudiant etudiant) {
        Stage stage = new Stage(sujet, date(annee, 2, 1), date(annee, 6, 30),
                (annee - 1) + "/" + annee, etudiant);
        stage.setStatut(statut);
        return stage;
    }
}
