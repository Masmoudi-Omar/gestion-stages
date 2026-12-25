package spring.stage.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Administrateur;
import spring.stage.model.Enseignant;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Role;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.PersonneRepository;
import spring.stage.repository.RoleRepository;

@Service
@Transactional
public class UtilisateurServiceImpl implements IUtilisateurService {

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private RoleRepository roleRepos;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Secured("ROLE_ADMIN")
    public Personne creer(Personne personne) {
        // Avec un id, save() ecraserait un compte existant
        if (personne.getId() != null)
            throw new IllegalArgumentException("Un nouveau compte ne doit pas avoir d'id");
        if (estVide(personne.getPassword()))
            throw new IllegalArgumentException("Le mot de passe est obligatoire");
        verifierUnicite(personne);

        // On remplace les roles recus : ils ne doivent pas venir du formulaire
        Role role = trouverRole(personne);
        personne.getRoles().clear();
        personne.getRoles().add(role);
        personne.setActived(true);
        personne.setPassword(passwordEncoder.encode(personne.getPassword()));
        return personneRepos.save(personne);
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Personne modifier(Personne personne) {
        Personne existant = findById(personne.getId());
        verifierUnicite(personne);

        if (existant instanceof Etudiant ancien && personne instanceof Etudiant nouveau) {
            ancien.setMatricule(nouveau.getMatricule());
            ancien.setFiliere(nouveau.getFiliere());
        } else if (existant instanceof Enseignant ancien && personne instanceof Enseignant nouveau) {
            ancien.setDepartement(nouveau.getDepartement());
        } else if (!(existant instanceof Administrateur && personne instanceof Administrateur)) {
            throw new IllegalArgumentException("Le type du compte ne peut pas changer");
        }

        existant.setNom(personne.getNom());
        existant.setPrenom(personne.getPrenom());
        existant.setEmail(personne.getEmail());
        existant.setUsername(personne.getUsername());

        // Un mot de passe identique au hash stocke n'est pas un nouveau mot de passe
        String password = personne.getPassword();
        if (!estVide(password) && !password.equals(existant.getPassword()))
            existant.setPassword(passwordEncoder.encode(password));

        return personneRepos.saveAndFlush(existant);
    }

    @Override
    @Secured("ROLE_ADMIN")
    public void desactiver(Long id) {
        changerEtat(id, false);
    }

    @Override
    @Secured("ROLE_ADMIN")
    public void activer(Long id) {
        changerEtat(id, true);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Personne findById(Long id) {
        return personneRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucun compte avec l'id " + id));
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public List<Personne> findByRole(String role) {
        return personneRepos.findByRolesRoleOrderByNomAsc(role);
    }

    private void changerEtat(Long id, boolean actived) {
        Personne personne = findById(id);
        personne.setActived(actived);
        personneRepos.saveAndFlush(personne);
    }

    private void verifierUnicite(Personne personne) {
        if (appartientAUnAutre(personneRepos.findByUsername(personne.getUsername()), personne))
            throw new IllegalArgumentException("Ce nom d'utilisateur est deja pris");
        if (personne instanceof Etudiant etudiant
                && appartientAUnAutre(etudiantRepos.findByMatricule(etudiant.getMatricule()), personne))
            throw new IllegalArgumentException("Ce matricule est deja utilise");
    }

    private boolean appartientAUnAutre(Optional<? extends Personne> trouve, Personne personne) {
        return trouve.isPresent() && !trouve.get().getId().equals(personne.getId());
    }

    // Le role est cree a la premiere utilisation s'il n'existe pas encore en base
    private Role trouverRole(Personne personne) {
        Role role;
        if (personne instanceof Etudiant)
            role = new Role("ROLE_ETUDIANT", "Etudiant stagiaire");
        else if (personne instanceof Enseignant)
            role = new Role("ROLE_ENSEIGNANT", "Enseignant encadrant");
        else if (personne instanceof Administrateur)
            role = new Role("ROLE_ADMIN", "Administrateur pedagogique");
        else
            throw new IllegalArgumentException("Le compte doit etre un etudiant, un enseignant ou un administrateur");
        return roleRepos.findById(role.getRole()).orElseGet(() -> roleRepos.save(role));
    }

    private boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
