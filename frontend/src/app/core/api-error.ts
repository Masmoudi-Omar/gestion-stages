import { HttpErrorResponse } from '@angular/common/http';
import { ErreurApi } from './models';

/**
 * Extrait le message lisible d'une erreur HTTP.
 * Le backend renvoie toujours {"message": "...", "statut": n} (GestionErreursRest,
 * SecurityConfig, AuthRestController).
 */
export function extraireMessage(erreur: unknown, messageParDefaut: string): string {
  if (erreur instanceof HttpErrorResponse) {
    const corps: unknown = erreur.error;
    if (corps !== null && typeof corps === 'object' && 'message' in corps) {
      const message = (corps as ErreurApi).message;
      if (typeof message === 'string' && message.trim() !== '') {
        return message;
      }
    }
    if (erreur.status === 0) {
      return 'Le serveur est injoignable. Vérifiez votre connexion.';
    }
    if (erreur.status === 401) {
      return 'Session expirée. Veuillez vous reconnecter.';
    }
    if (erreur.status === 403) {
      return 'Accès refusé.';
    }
    if (erreur.status === 404) {
      return 'Ressource introuvable.';
    }
  }
  return messageParDefaut;
}
