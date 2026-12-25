package spring.stage.model;

/**
 * Etat d'une etape : l'etudiant soumet, l'encadrant valide ou rejette.
 * Stocke en base sous forme de texte (EnumType.STRING).
 */
public enum StatutEtape {
    EN_ATTENTE,
    SOUMISE,
    VALIDEE,
    REJETEE
}
