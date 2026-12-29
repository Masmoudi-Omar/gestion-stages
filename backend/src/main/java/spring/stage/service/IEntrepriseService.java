package spring.stage.service;

import java.util.List;

import org.springframework.data.domain.Page;

import spring.stage.model.Entreprise;

/**
 * Gestion des entreprises d'accueil (espace administrateur).
 *
 * Regles non respectees (champs vides, id inattendu...) : IllegalArgumentException,
 * avec un message affichable dans le formulaire.
 * Id inconnu : NoSuchElementException.
 */
public interface IEntrepriseService {

    /**
     * Recherche paginee sur la raison sociale. Un mot cle vide ramene tout,
     * trie par raison sociale.
     */
    Page<Entreprise> rechercher(String motCle, int page, int taille);

    List<Entreprise> findAll();

    Entreprise findById(Long id);

    Entreprise creer(Entreprise entreprise);

    Entreprise modifier(Entreprise entreprise);

    /**
     * Refuse la suppression si un stage reference encore l'entreprise :
     * l'historique des stages ne doit jamais etre supprime avec elle.
     */
    void supprimer(Long id);
}
