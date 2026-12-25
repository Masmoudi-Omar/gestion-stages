package spring.stage.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Role de securite : ROLE_ADMIN, ROLE_ENSEIGNANT ou ROLE_ETUDIANT.
 * La cle primaire est le nom du role lui-meme.
 */
@Entity
public class Role implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(length = 50)
    private String role;

    @Size(max = 100)
    @Column(length = 100)
    private String description;

    @ManyToMany(mappedBy = "roles")
    private Collection<Personne> personnes = new ArrayList<Personne>();

    public Role() {
        super();
    }

    public Role(String role, String description) {
        super();
        this.role = role;
        this.description = description;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @JsonIgnore
    public Collection<Personne> getPersonnes() {
        return personnes;
    }

    public void setPersonnes(Collection<Personne> personnes) {
        this.personnes = personnes;
    }

    @Override
    public String toString() {
        return "Role [role=" + role
                + ", description=" + description + "]";
    }
}
