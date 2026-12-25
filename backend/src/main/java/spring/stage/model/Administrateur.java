package spring.stage.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Administrateur pedagogique. Aucun champ propre.
 */
@Entity
@DiscriminatorValue("administrateur")
public class Administrateur extends Personne {

    private static final long serialVersionUID = 1L;

    public Administrateur() {
        super();
    }

    public Administrateur(String nom, String prenom, String email, String username, String password) {
        super(nom, prenom, email, username, password);
    }

    @Override
    public String toString() {
        return "Administrateur [id=" + id
                + ", nom=" + nom
                + ", prenom=" + prenom + "]";
    }
}
