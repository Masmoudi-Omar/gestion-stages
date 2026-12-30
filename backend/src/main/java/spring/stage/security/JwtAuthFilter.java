package spring.stage.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lit le jeton de l'en-tete "Authorization: Bearer ..." et connecte
 * l'utilisateur pour la duree de la requete.
 *
 * Pas de @Component : Spring Boot appliquerait alors ce filtre a toutes les
 * URLs. SecurityConfig le cree et l'ajoute seulement a la chaine /api.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    public JwtAuthFilter(JwtUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String entete = request.getHeader("Authorization");
        if (entete != null && entete.startsWith(PREFIXE))
            authentifier(entete.substring(PREFIXE.length()));
        chain.doFilter(request, response);
    }

    // Jeton invalide : on ne connecte personne, la chaine repondra 401
    private void authentifier(String token) {
        try {
            // Relu en base a chaque requete : un compte desactive perd l'acces aussitot
            UserDetails user = userDetailsService.loadUserByUsername(jwtUtil.extraireUsername(token));
            if (!user.isEnabled())
                return;
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    user, null, user.getAuthorities()));
            SecurityContextHolder.setContext(context);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            logger.debug("Jeton refuse : " + e.getMessage());
        }
    }
}
