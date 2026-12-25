package spring.stage.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Personne;
import spring.stage.model.Role;
import spring.stage.repository.PersonneRepository;

/**
 * Fournit a Spring Security les comptes de la table personne.
 * Remplace auth.jdbcAuthentication() de l'atelier 06.
 */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    @Autowired
    private PersonneRepository personneRepos;

    // @Transactional : la collection roles est chargee a la demande (lazy)
    @Override
    @Transactional
    public UserDetails loadUserByUsername(String username) {
        Personne personne = personneRepos.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur inconnu"));
        String[] roles = personne.getRoles().stream().map(Role::getRole).toArray(String[]::new);
        return User.withUsername(personne.getUsername())
                .password(personne.getPassword())
                .authorities(roles)
                .disabled(!personne.isActived())
                .build();
    }
}
