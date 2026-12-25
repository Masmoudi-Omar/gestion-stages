package spring.stage.model;

import java.io.Serializable;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * Livrable depose par l'etudiant : un lien, jamais un fichier.
 */
@Entity
public class Livrable implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Size(min = 2, max = 100)
    @Column(length = 100)
    private String titre;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    // http(s) uniquement : le lien est affiche a l'encadrant, on refuse "javascript:".
    @NotNull
    @Size(max = 500)
    @Pattern(regexp = "https?://.+")
    @Column(length = 500)
    private String lien;

    @Temporal(TemporalType.DATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateDepot = new Date();

    @ManyToOne(optional = false)
    private Stage stage;

    public Livrable() {
        super();
    }

    public Livrable(String titre, String description, String lien, Stage stage) {
        super();
        this.titre = titre;
        this.description = description;
        this.lien = lien;
        this.stage = stage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLien() {
        return lien;
    }

    public void setLien(String lien) {
        this.lien = lien;
    }

    public Date getDateDepot() {
        return dateDepot;
    }

    public void setDateDepot(Date dateDepot) {
        this.dateDepot = dateDepot;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @Override
    public String toString() {
        return "Livrable [id=" + id
                + ", titre=" + titre
                + ", description=" + description
                + ", lien=" + lien
                + ", dateDepot=" + dateDepot + "]";
    }
}
