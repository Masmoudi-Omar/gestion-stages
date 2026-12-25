package spring.stage.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.transaction.Transactional;

import spring.stage.model.Administrateur;
import spring.stage.model.Enseignant;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Role;
import spring.stage.repository.PersonneRepository;
import spring.stage.repository.RoleRepository;

/**
 * Les URLs testees n'ont pas toutes un controleur :
 * 404 signifie donc "la securite a laisse passer".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecuriteSsrTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PersonneRepository personneRepos;

    @Autowired
    private RoleRepository roleRepos;

    @Autowired
    private PasswordEncoder encoder;

    @BeforeEach
    void creerComptes() {
        String hash = encoder.encode("secret");
        enregistrer(new Administrateur("Admin", "Un", "a@test.tn", "admin", hash), "ROLE_ADMIN");
        enregistrer(new Enseignant("Prof", "Un", "p@test.tn", "prof", hash, "Info"), "ROLE_ENSEIGNANT");
        enregistrer(new Etudiant("Etud", "Un", "e@test.tn", "etud", hash, "M001", "GL"), "ROLE_ETUDIANT");
    }

    private void enregistrer(Personne personne, String role) {
        personne.getRoles().add(roleRepos.save(new Role(role, role)));
        personneRepos.saveAndFlush(personne);
    }

    @Test
    void chaqueActeurArriveSurSonEspace() throws Exception {
        mvc.perform(formLogin().user("admin").password("secret")).andExpect(redirectedUrl("/admin"));
        mvc.perform(formLogin().user("prof").password("secret")).andExpect(redirectedUrl("/enseignant"));
        mvc.perform(formLogin().user("etud").password("secret")).andExpect(status().isForbidden());
    }

    @Test
    void loginRefuse() throws Exception {
        mvc.perform(formLogin().user("admin").password("faux"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());

        Personne prof = personneRepos.findByUsername("prof").get();
        prof.setActived(false);
        personneRepos.saveAndFlush(prof);
        mvc.perform(formLogin().user("prof").password("secret"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @Test
    void visiteurRedirigeVersLogin() throws Exception {
        for (String url : new String[] { "/admin", "/enseignant/x", "/statistiques", "/autre" })
            mvc.perform(get(url)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void chaqueRoleResteDansSonEspace() throws Exception {
        mvc.perform(get("/admin/x").with(user("a").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get("/statistiques/x").with(user("a").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get("/enseignant/x").with(user("p").roles("ENSEIGNANT"))).andExpect(status().isNotFound());

        mvc.perform(get("/admin").with(user("p").roles("ENSEIGNANT"))).andExpect(status().isForbidden());
        mvc.perform(get("/statistiques").with(user("p").roles("ENSEIGNANT"))).andExpect(status().isForbidden());
        mvc.perform(get("/enseignant").with(user("a").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("e").roles("ETUDIANT"))).andExpect(status().isForbidden());
    }

    @Test
    void csrfObligatoireSurLesFormulaires() throws Exception {
        mvc.perform(post("/admin/x").with(user("a").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/x").with(user("a").roles("ADMIN")).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/logout").with(user("a").roles("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));
    }
}
