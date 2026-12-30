package spring.stage.service;

import java.util.List;

import spring.stage.model.Livrable;

/**
 * Livrables d'un stage : un titre, une description et un lien (jamais de fichier).
 * L'ajout, la modification et la suppression sont reserves a l'etudiant.
 *
 * Donnees invalides : IllegalArgumentException.
 * Id inconnu : NoSuchElementException.
 */
public interface ILivrableService {

    /** Livrables d'un stage, du plus recent au plus ancien. */
    List<Livrable> findByStage(Long idStage);

    Livrable findById(Long id);

    /** Ajoute un livrable au stage ; la date de depot est fixee a aujourd'hui. */
    Livrable ajouter(Long idStage, Livrable livrable);

    /** Modifie titre, description et lien ; le stage et la date de depot ne changent pas. */
    Livrable modifier(Long id, Livrable livrable);

    void supprimer(Long id);
}
