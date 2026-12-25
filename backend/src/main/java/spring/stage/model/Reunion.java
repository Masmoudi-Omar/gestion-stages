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
 * Reunion de suivi entre l'encadrant et l'etudiant.
 */
@Entity
public class Reunion implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Temporal(TemporalType.DATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateReunion;

    // Exemples : presentiel, visioconference.
    @Size(max = 50)
    @Column(length = 50)
    private String modalite;

    @Size(max = 2000)
    @Column(length = 2000)
    private String compteRendu;

    @ManyToOne(optional = false)
    private Stage stage;

    public Reunion() {
        super();
    }

    public Reunion(Date dateReunion, String modalite, String compteRendu, Stage stage) {
        super();
        this.dateReunion = dateReunion;
        this.modalite = modalite;
        this.compteRendu = compteRendu;
        this.stage = stage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Date getDateReunion() {
        return dateReunion;
    }

    public void setDateReunion(Date dateReunion) {
        this.dateReunion = dateReunion;
    }

    public String getModalite() {
        return modalite;
    }

    public void setModalite(String modalite) {
        this.modalite = modalite;
    }

    public String getCompteRendu() {
        return compteRendu;
    }

    public void setCompteRendu(String compteRendu) {
        this.compteRendu = compteRendu;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @Override
    public String toString() {
        return "Reunion [id=" + id
                + ", dateReunion=" + dateReunion
                + ", modalite=" + modalite
                + ", compteRendu=" + compteRendu + "]";
    }
}
