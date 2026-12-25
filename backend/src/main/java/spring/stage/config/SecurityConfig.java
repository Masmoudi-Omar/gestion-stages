package spring.stage.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * PHASE 0 - configuration TEMPORAIRE et permissive.
 *
 * Spring Security verrouille toutes les URLs des son ajout au pom.
 * Cette classe ouvre tout pour que B, C et D ne soient pas bloques
 * pendant la semaine 1.
 *
 * Elle sera remplacee par les deux vraies chaines en semaine 2 :
 *   - phase 4 : chaine SSR (form login + session) pour /admin et /enseignant
 *   - phase 5 : chaine API (JWT, stateless) pour /api
 *
 * Proprietaire : etudiant A. Ne pas modifier sans le prevenir.
 *
 * Note Spring Security 7 : le DSL lambda est obligatoire,
 * .and() et authorizeRequests() n'existent plus.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * Encodeur de mots de passe utilise des la phase 4.
     * Les ateliers utilisent NoOpPasswordEncoder (mots de passe en clair) :
     * acceptable pour une demonstration, pas pour un projet rendu.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
