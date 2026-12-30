package spring.stage.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Cree et verifie les jetons JWT.
 */
@Component
public class JwtUtil {

    private final SecretKey cle;
    private final long dureeMinutes;

    // Sans secret configure, une cle aleatoire est creee a chaque demarrage :
    // aucun secret dans Git, mais il faut se reconnecter apres un redemarrage.
    public JwtUtil(@Value("${jwt.secret:}") String secret,
            @Value("${jwt.duree-minutes:120}") long dureeMinutes) {
        this.cle = secret.isBlank()
                ? Jwts.SIG.HS256.key().build()
                : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.dureeMinutes = dureeMinutes;
    }

    public String generer(String username) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(username)
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + dureeMinutes * 60_000))
                .signWith(cle)
                .compact();
    }

    /**
     * Renvoie le username du jeton.
     * Leve une JwtException si le jeton est invalide ou expire.
     */
    public String extraireUsername(String token) {
        return Jwts.parser().verifyWith(cle).build()
                .parseSignedClaims(token).getPayload().getSubject();
    }
}
