package spring.stage.security;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login de l'application Angular : username + password contre un jeton JWT.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

    public record LoginRequest(String username, String password) { }

    public record LoginResponse(String token, String username, List<String> roles) { }

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest demande) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(demande.username(), demande.password()));
            // On ne garde que les roles : Spring Security 7 ajoute d'autres autorites (FACTOR_...)
            List<String> roles = AuthorityUtils.authorityListToSet(auth.getAuthorities()).stream()
                    .filter(a -> a.startsWith("ROLE_")).toList();
            return ResponseEntity.ok(new LoginResponse(jwtUtil.generer(auth.getName()), auth.getName(), roles));
        } catch (AuthenticationException e) {
            // Meme message dans tous les cas : ne pas reveler si le compte existe
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Identifiants incorrects", "statut", 401));
        }
    }
}
