package spring.stage.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Entite centrale : tout le suivi (etapes, livrables, reunions, observations)
 * s'y rattache. Supprimer un stage supprime son suivi (CascadeType.ALL).
 */
@Entity
public class Stage implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Size(min = 3, max = 200)
    @Column(length = 200)
    private String sujet;

    @NotNull
    @Temporal(TemporalType.DATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateDebut;

    @NotNull
    @Temporal(TemporalType.DATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateFin;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private StatutStage statut = StatutStage.EN_ATTENTE;

    // Format attendu : 2026/2027
    @Pattern(regexp = "\\d{4}/\\d{4}")
    @Column(length = 9)
    private String anneeUniversitaire;

    @ManyToOne(optional = false)
    private Etudiant etudiant;

    // Null tant que l'administrateur n'a pas affecte d'encadrant.
    @ManyToOne
    private Enseignant encadrant;

    // Null tant qu'aucune entreprise n'est affectee.
    @ManyToOne
    private Entreprise entreprise;

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL)
    private Collection<Etape> etapes = new ArrayList<Etape>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL)
    private Collection<Livrable> livrables = new ArrayList<Livrable>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL)
    private Collection<Reunion> reunions = new ArrayList<Reunion>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL)
    private Collection<Observation> observations = new ArrayList<Observation>();

    public Stage() {
        super();
    }

    public Stage(String sujet, Date dateDebut, Date dateFin,
            String anneeUniversitaire, Etudiant etudiant) {
        super();
        this.sujet = sujet;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.anneeUniversitaire = anneeUniversitaire;
        this.etudiant = etudiant;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSujet() {
        return sujet;
    }

    public void setSujet(String sujet) {
        this.sujet = sujet;
    }

    public Date getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(Date dateDebut) {
        this.dateDebut = dateDebut;
    }

    public Date getDateFin() {
        return dateFin;
    }

    public void setDateFin(Date dateFin) {
        this.dateFin = dateFin;
    }

    public StatutStage getStatut() {
        return statut;
    }

    public void setStatut(StatutStage statut) {
        this.statut = statut;
    }

    public String getAnneeUniversitaire() {
        return anneeUniversitaire;
    }

    public void setAnneeUniversitaire(String anneeUniversitaire) {
        this.anneeUniversitaire = anneeUniversitaire;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Enseignant getEncadrant() {
        return encadrant;
    }

    public void setEncadrant(Enseignant encadrant) {
        this.encadrant = encadrant;
    }

    public Entreprise getEntreprise() {
        return entreprise;
    }

    public void setEntreprise(Entreprise entreprise) {
        this.entreprise = entreprise;
    }

    @JsonIgnore
    public Collection<Etape> getEtapes() {
        return etapes;
    }

    public void setEtapes(Collection<Etape> etapes) {
        this.etapes = etapes;
    }

    @JsonIgnore
    public Collection<Livrable> getLivrables() {
        return livrables;
    }

    public void setLivrables(Collection<Livrable> livrables) {
        this.livrables = livrables;
    }

    @JsonIgnore
    public Collection<Reunion> getReunions() {
        return reunions;
    }

    public void setReunions(Collection<Reunion> reunions) {
        this.reunions = reunions;
    }

    @JsonIgnore
    public Collection<Observation> getObservations() {
        return observations;
    }

    public void setObservations(Collection<Observation> observations) {
        this.observations = observations;
    }

    @Override
    public String toString() {
        return "Stage [id=" + id
                + ", sujet=" + sujet
                + ", dateDebut=" + dateDebut
                + ", dateFin=" + dateFin
                + ", statut=" + statut
                + ", anneeUniversitaire=" + anneeUniversitaire + "]";
    }
}
