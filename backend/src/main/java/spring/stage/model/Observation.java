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
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * Observation ou recommandation redigee par un enseignant sur un stage.
 */
@Entity
public class Observation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Size(min = 2, max = 2000)
    @Column(length = 2000)
    private String contenu;

    // Texte libre, exemples : observation, recommandation.
    @Size(max = 50)
    @Column(length = 50)
    private String type;

    @Temporal(TemporalType.DATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateCreation = new Date();

    @ManyToOne(optional = false)
    private Stage stage;

    @ManyToOne(optional = false)
    private Enseignant auteur;

    public Observation() {
        super();
    }

    public Observation(String contenu, String type, Stage stage, Enseignant auteur) {
        super();
        this.contenu = contenu;
        this.type = type;
        this.stage = stage;
        this.auteur = auteur;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Date getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(Date dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public Enseignant getAuteur() {
        return auteur;
    }

    public void setAuteur(Enseignant auteur) {
        this.auteur = auteur;
    }

    @Override
    public String toString() {
        return "Observation [id=" + id
                + ", contenu=" + contenu
                + ", type=" + type
                + ", dateCreation=" + dateCreation + "]";
    }
}
