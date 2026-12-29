import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Protege toutes les pages de l'espace etudiant : redirige vers /login si pas de jeton. */
export const authGuard: CanActivateFn = (_route, etat) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.estConnecte()) {
    return true;
  }
  return router.createUrlTree(['/login'], { queryParams: { retour: etat.url } });
};
