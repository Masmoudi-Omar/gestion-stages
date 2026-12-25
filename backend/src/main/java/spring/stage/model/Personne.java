package spring.stage.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Parent de Etudiant, Enseignant et Administrateur, et compte de connexion.
 * SINGLE_TABLE : une seule table pour toute la hierarchie, la colonne
 * type_personne distingue les lignes.
 */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type_personne")
@DiscriminatorValue("personne")
public class Personne implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    @NotNull
    @Size(min = 2, max = 50)
    @Column(length = 50)
    protected String nom;

    @NotNull
    @Size(min = 2, max = 50)
    @Column(length = 50)
    protected String prenom;

    @NotNull
    @Size(max = 100)
    @Email
    @Column(length = 100)
    protected String email;

    @NotNull
    @Size(min = 3, max = 50)
    @Column(length = 50, unique = true)
    protected String username;

    // Hash BCrypt, jamais le mot de passe en clair. Pas de @NotNull : le formulaire
    // de modification ne renvoie pas le mot de passe, @Valid echouerait.
    @Column(length = 100, nullable = false)
    protected String password;

    protected boolean actived = true;

    @ManyToMany
    @JoinTable(name = "personne_roles",
            joinColumns = @JoinColumn(name = "personne_id"),
            inverseJoinColumns = @JoinColumn(name = "role"))
    protected Collection<Role> roles = new ArrayList<Role>();

    public Personne() {
        super();
    }

    public Personne(String nom, String prenom, String email, String username, String password) {
        super();
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.username = username;
        this.password = password;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    @JsonIgnore
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isActived() {
        return actived;
    }

    public void setActived(boolean actived) {
        this.actived = actived;
    }

    public Collection<Role> getRoles() {
        return roles;
    }

    public void setRoles(Collection<Role> roles) {
        this.roles = roles;
    }

    @Override
    public String toString() {
        return "Personne [id=" + id
                + ", nom=" + nom
                + ", prenom=" + prenom
                + ", email=" + email
                + ", username=" + username
                + ", actived=" + actived + "]";
    }
}
