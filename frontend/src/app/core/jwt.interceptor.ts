import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

/**
 * Ajoute l'en-tete Authorization: Bearer <jeton> a chaque appel /api,
 * sauf le login. Sur un 401 (jeton expire ou invalide), efface la session
 * et renvoie vers /login.
 */
export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const estApi = req.url.startsWith(environment.apiUrl);
  const estLogin = req.url === `${environment.apiUrl}/auth/login`;
  const token = auth.token();

  let requete = req;
  if (estApi && !estLogin && token) {
    requete = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(requete).pipe(
    catchError((erreur: unknown) => {
      if (
        erreur instanceof HttpErrorResponse &&
        estApi &&
        !estLogin &&
        erreur.status === 401
      ) {
        auth.viderSession();
        void router.navigate(['/login']);
      }
      return throwError(() => erreur);
    }),
  );
};
