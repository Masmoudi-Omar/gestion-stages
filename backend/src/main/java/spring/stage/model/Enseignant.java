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
 * Enseignant encadrant. La collection stages contient les stages qu'il encadre.
 */
@Entity
@DiscriminatorValue("enseignant")
public class Enseignant extends Personne {

    private static final long serialVersionUID = 1L;

    @NotNull
    @Size(min = 2, max = 50)
    @Column(length = 50)
    private String departement;

    @OneToMany(mappedBy = "encadrant")
    private Collection<Stage> stages = new ArrayList<Stage>();

    public Enseignant() {
        super();
    }

    public Enseignant(String nom, String prenom, String email,
            String username, String password, String departement) {
        super(nom, prenom, email, username, password);
        this.departement = departement;
    }

    public String getDepartement() {
        return departement;
    }

    public void setDepartement(String departement) {
        this.departement = departement;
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
        return "Enseignant [id=" + id
                + ", nom=" + nom
                + ", prenom=" + prenom
                + ", departement=" + departement + "]";
    }
}
