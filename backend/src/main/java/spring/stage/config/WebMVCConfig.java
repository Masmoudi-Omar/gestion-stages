package spring.stage.config;

import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Pages sans controleur : login et pages d'erreur.
 */
@Configuration
public class WebMVCConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/login");
        registry.addViewController("/login").setViewName("login");
    }

    /**
     * Associe les erreurs 403, 404 et 500 aux pages templates/erreur/.
     * Spring Boot ne cherche par defaut que dans templates/error/.
     * null = page d'erreur par defaut de Spring Boot.
     */
    @Bean
    public ErrorViewResolver pagesErreur() {
        return (request, status, model) -> {
            if (status != HttpStatus.FORBIDDEN && status != HttpStatus.NOT_FOUND
                    && status != HttpStatus.INTERNAL_SERVER_ERROR)
                return null;
            String vue = "erreur/" + status.value();
            boolean existe = new ClassPathResource("templates/" + vue + ".html").exists();
            return existe ? new ModelAndView(vue, model, status) : null;
        };
    }
}
