package spring.stage.service;

import java.util.Map;

import spring.stage.model.StatutStage;

/**
 * Statistiques des stages : compteurs par statut, par entreprise et par
 * encadrant, plus la progression moyenne des stages.
 */
public interface IStatistiqueService {

    long totalStages();

    /** Une entree pour chaque valeur de StatutStage, meme a zero. */
    Map<StatutStage, Long> nombreParStatut();

    /** Nombre de stages par raison sociale, plus "Non affectée" si besoin. */
    Map<String, Long> nombreParEntreprise();

    /** Nombre de stages par encadrant, plus "Non affecté" si besoin. */
    Map<String, Long> nombreParEncadrant();

    /**
     * Moyenne, en pourcentage, de la progression de chaque stage :
     * etapes VALIDEE / nombre total d'etapes. Un stage sans etape vaut 0.
     */
    double progressionMoyenne();
}
