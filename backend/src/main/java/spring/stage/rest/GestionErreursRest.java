package spring.stage.rest;

import java.util.NoSuchElementException;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduit les exceptions de l'API REST vers le format d'erreur unique du projet :
 * {"message": "...", "statut": n}. Aucune trace technique n'est renvoyee au client.
 *
 * - validation (@Valid) / corps illisible / parametre invalide -> 400
 * - noeud inexistant -> 404
 * - regle metier non respectee (etape deja soumise, stage clos...) -> 409
 * - stage d'un autre etudiant, role refuse par @Secured -> 403
 */
@RestControllerAdvice
public class GestionErreursRest {

    public record ErreurDTO(String message, int statut) {
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurDTO> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("Donnees invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ErreurDTO> requeteInvalide(Exception e) {
        return erreur(HttpStatus.BAD_REQUEST, "Requete invalide");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErreurDTO> donneesInvalides(IllegalArgumentException e) {
        return erreur(HttpStatus.BAD_REQUEST, messageOuDefaut(e, "Donnees invalides"));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ErreurDTO> introuvable(NoSuchElementException e) {
        return erreur(HttpStatus.NOT_FOUND, messageOuDefaut(e, "Ressource introuvable"));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErreurDTO> regleMetier(IllegalStateException e) {
        return erreur(HttpStatus.CONFLICT, messageOuDefaut(e, "Action impossible dans cet etat"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErreurDTO> accesRefuse(AccessDeniedException e) {
        return erreur(HttpStatus.FORBIDDEN, messageOuDefaut(e, "Acces refuse"));
    }

    private ResponseEntity<ErreurDTO> erreur(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(new ErreurDTO(message, statut.value()));
    }

    private String messageOuDefaut(RuntimeException e, String defaut) {
        return e.getMessage() == null || e.getMessage().isBlank() ? defaut : e.getMessage();
    }
}
