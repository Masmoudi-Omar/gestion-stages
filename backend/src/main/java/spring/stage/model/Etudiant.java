package spring.stage.model;

import java.util.ArrayList;
import java.util.Collection;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Etudiant stagiaire. La collection stages est son historique.
 */
@Entity
@DiscriminatorValue("etudiant")
public class Etudiant extends Personne {

    private static final long serialVersionUID = 1L;

    @NotNull
    @Size(min = 3, max = 20)
    @Column(length = 20, unique = true)
    private String matricule;

    @NotNull
    @Size(min = 2, max = 50)
    @Column(length = 50)
    private String filiere;

    @OneToMany(mappedBy = "etudiant")
    private Collection<Stage> stages = new ArrayList<Stage>();

    public Etudiant() {
        super();
    }

    public Etudiant(String nom, String prenom, String email, String username,
            String password, String matricule, String filiere) {
        super(nom, prenom, email, username, password);
        this.matricule = matricule;
        this.filiere = filiere;
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    @JsonIgnore
    public Collection<Stage> getStages() {
        return stages;
    }

    public void setStages(Collection<Stage> stages) {
        this.stages = stages;
    }

    @Override
    public String toString() {
        return "Etudiant [id=" + id
                + ", nom=" + nom
                + ", prenom=" + prenom
                + ", matricule=" + matricule
                + ", filiere=" + filiere + "]";
    }
}
