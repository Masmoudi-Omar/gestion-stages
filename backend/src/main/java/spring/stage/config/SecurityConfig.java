package spring.stage.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import spring.stage.security.JwtAuthFilter;
import spring.stage.security.JwtUtil;

/**
 * Securite de l'application.
 *
 * Proprietaire : etudiant A. Ne pas modifier sans le prevenir.
 *
 * Note Spring Security 7 : le DSL lambda est obligatoire,
 * .and() et authorizeRequests() n'existent plus.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfig {

    /**
     * Chaine 1 : l'API REST consommee par Angular (jeton JWT, sans session).
     * CSRF inutile ici : le navigateur n'envoie jamais le jeton tout seul.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http, JwtUtil jwtUtil,
            UserDetailsService userDetailsService) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login").permitAll()
                .anyRequest().hasRole("ETUDIANT"))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                        repondreErreur(response, 401, "Authentification requise"))
                .accessDeniedHandler((request, response, e) ->
                        repondreErreur(response, 403, "Acces refuse")))
            .addFilterBefore(new JwtAuthFilter(jwtUtil, userDetailsService),
                    UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // Meme format d'erreur que le reste de l'API : {"message": ..., "statut": ...}
    private void repondreErreur(HttpServletResponse response, int statut, String message) throws IOException {
        response.setStatus(statut);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"statut\":" + statut + "}");
    }

    /**
     * Chaine 2 : les pages Thymeleaf (formulaire de login + session).
     * CSRF reste actif : Thymeleaf ajoute le champ _csrf dans chaque th:action.
     */
    @Bean
    @Order(2)
    public SecurityFilterChain ssrChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // sans cette ligne, les pages d'erreur seraient redirigees vers /login
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/", "/login", "/css/**").permitAll()
                .requestMatchers("/admin/**", "/statistiques/**").hasRole("ADMIN")
                .requestMatchers("/enseignant/**").hasRole("ENSEIGNANT")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(this::redirigerSelonRole)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .permitAll());
        return http.build();
    }

    // Chaque acteur arrive sur son espace apres le login
    private void redirigerSelonRole(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        var roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
        if (roles.contains("ROLE_ADMIN"))
            response.sendRedirect(request.getContextPath() + "/admin");
        else if (roles.contains("ROLE_ENSEIGNANT"))
            response.sendRedirect(request.getContextPath() + "/enseignant");
        else
            // l'etudiant utilise l'application Angular, pas ces pages
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    // Utilise par AuthRestController pour verifier username et password
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Les ateliers utilisent NoOpPasswordEncoder (mots de passe en clair) :
     * acceptable pour une demonstration, pas pour un projet rendu.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
