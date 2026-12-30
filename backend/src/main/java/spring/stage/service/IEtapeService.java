package spring.stage.service;

import java.util.List;

import spring.stage.model.Etape;
import spring.stage.model.Stage;

/**
 * Etapes de progression d'un stage.
 *
 * Deroulement : l'etudiant soumet une etape (SOUMISE), l'encadrant la valide
 * (VALIDEE) ou la rejette (REJETEE). Une etape rejetee peut etre soumise a nouveau.
 *
 * Regles non respectees : IllegalStateException.
 * Id inconnu : NoSuchElementException.
 * Donnees invalides : IllegalArgumentException.
 */
public interface IEtapeService {

    /**
     * Genere la liste fixe des etapes par defaut pour un stage deja enregistre.
     * Refuse un stage qui possede deja des etapes.
     */
    List<Etape> genererEtapes(Stage stage);

    /** Etapes d'un stage, triees par ordre croissant. */
    List<Etape> findByStage(Long idStage);

    Etape findById(Long idEtape);

    /** L'etudiant declare l'etape terminee. EN_ATTENTE ou REJETEE -> SOUMISE. */
    Etape soumettre(Long idEtape);

    /** L'encadrant valide une etape soumise. SOUMISE -> VALIDEE. */
    Etape valider(Long idEtape);

    /** L'encadrant rejette une etape soumise. SOUMISE -> REJETEE. */
    Etape rejeter(Long idEtape);
}
