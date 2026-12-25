package spring.stage.service;

import java.util.List;

import spring.stage.model.Personne;

/**
 * Gestion des comptes : etudiants, enseignants et administrateurs.
 *
 * Regles non respectees (username deja pris, mot de passe vide...) :
 * IllegalArgumentException, avec un message affichable dans le formulaire.
 * Id inconnu : NoSuchElementException.
 *
 * Ecriture reservee a ROLE_ADMIN, lecture a ROLE_ADMIN et ROLE_ENSEIGNANT.
 */
public interface IUtilisateurService {

    /**
     * Cree un compte actif. Le mot de passe est recu en clair et stocke hache.
     * Le role est deduit du type : Etudiant, Enseignant ou Administrateur.
     */
    Personne creer(Personne personne);

    /**
     * Modifie les informations d'un compte a partir de l'objet du formulaire.
     * Mot de passe vide : l'ancien est conserve.
     * Le role et l'etat actif ne changent jamais ici.
     */
    Personne modifier(Personne personne);

    /**
     * Desactive un compte au lieu de le supprimer : l'historique est conserve.
     */
    void desactiver(Long id);

    void activer(Long id);

    Personne findById(Long id);

    /**
     * Comptes ayant ce role, actifs ou non, tries par nom.
     * Exemple : findByRole("ROLE_ENSEIGNANT")
     */
    List<Personne> findByRole(String role);
}
