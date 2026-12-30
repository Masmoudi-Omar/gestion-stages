package spring.stage.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.ExpiredJwtException;
import jakarta.transaction.Transactional;

import spring.stage.model.Administrateur;
import spring.stage.model.Etudiant;
import spring.stage.model.Personne;
import spring.stage.model.Role;
import spring.stage.repository.PersonneRepository;
import spring.stage.repository.RoleRepository;

/**
 * /api/inconnu n'a pas de controleur : 404 signifie "la securite a laisse passer".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecuriteApiTest {

    private static final String URL = "/api/inconnu";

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
        enregistrer(new Etudiant("Etud", "Un", "e@test.tn", "etud", hash, "M001", "GL"), "ROLE_ETUDIANT");
        enregistrer(new Administrateur("Admin", "Un", "a@test.tn", "admin", hash), "ROLE_ADMIN");
    }

    private void enregistrer(Personne personne, String role) {
        personne.getRoles().add(roleRepos.save(new Role(role, role)));
        personneRepos.saveAndFlush(personne);
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private String token(String username) throws Exception {
        String json = login(username, "secret").andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private ResultActions appeler(String url, String token) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    @Test
    void loginRenvoieUnJetonUtilisable() throws Exception {
        login("etud", "secret").andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("etud"))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_ETUDIANT"));

        appeler(URL, token("etud")).andExpect(status().isNotFound());
    }

    @Test
    void loginRefuse() throws Exception {
        login("etud", "faux").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Identifiants incorrects"));
        login("inconnu", "secret").andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sansJetonValideRepond401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.statut").value(401));
        appeler(URL, "nimporte.quoi").andExpect(status().isUnauthorized());
        appeler(URL, "").andExpect(status().isUnauthorized());

        // signe avec une autre cle, puis expire
        appeler(URL, new JwtUtil("", 120).generer("etud")).andExpect(status().isUnauthorized());
        String secret = "un-secret-de-test-de-32-caracteres!!";
        String expire = new JwtUtil(secret, -1).generer("etud");
        assertThrows(ExpiredJwtException.class,
                () -> new JwtUtil(secret, 120).extraireUsername(expire));
    }

    @Test
    void compteDesactivePerdAccesAussitot() throws Exception {
        String token = token("etud");
        Personne etud = personneRepos.findByUsername("etud").get();
        etud.setActived(false);
        personneRepos.saveAndFlush(etud);

        appeler(URL, token).andExpect(status().isUnauthorized());
        login("etud", "secret").andExpect(status().isUnauthorized());
    }

    @Test
    void apiReserveeAuxEtudiants() throws Exception {
        appeler(URL, token("admin")).andExpect(status().isForbidden()).andExpect(jsonPath("$.statut").value(403));
    }

    @Test
    void leJetonNeDonnePasAccesAuxPages() throws Exception {
        appeler("/admin", token("admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/x").with(user("a").roles("ADMIN"))).andExpect(status().isNotFound());
    }
}
