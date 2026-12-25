package spring.stage.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Entreprise d'accueil.
 * Aucune cascade : supprimer une entreprise encore referencee par un stage
 * doit etre refuse par la base.
 */
@Entity
public class Entreprise implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Size(min = 2, max = 100)
    @Column(length = 100)
    private String raisonSociale;

    @Size(max = 150)
    @Column(length = 150)
    private String adresse;

    @NotNull
    @Size(min = 2, max = 50)
    @Column(length = 50)
    private String ville;

    @Size(max = 50)
    @Column(length = 50)
    private String secteur;

    @Size(max = 100)
    @Column(length = 100)
    private String contact;

    @OneToMany(mappedBy = "entreprise")
    private Collection<Stage> stages = new ArrayList<Stage>();

    public Entreprise() {
        super();
    }

    public Entreprise(String raisonSociale, String adresse, String ville,
            String secteur, String contact) {
        super();
        this.raisonSociale = raisonSociale;
        this.adresse = adresse;
        this.ville = ville;
        this.secteur = secteur;
        this.contact = contact;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRaisonSociale() {
        return raisonSociale;
    }

    public void setRaisonSociale(String raisonSociale) {
        this.raisonSociale = raisonSociale;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getSecteur() {
        return secteur;
    }

    public void setSecteur(String secteur) {
        this.secteur = secteur;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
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
        return "Entreprise [id=" + id
                + ", raisonSociale=" + raisonSociale
                + ", ville=" + ville
                + ", secteur=" + secteur + "]";
    }
}
