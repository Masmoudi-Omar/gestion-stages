import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Identifiants, ReponseConnexion } from './models';

const CLE_TOKEN = 'gs_token';
const CLE_USERNAME = 'gs_username';
const CLE_ROLES = 'gs_roles';

function lireRoles(): string[] {
  try {
    const brut = localStorage.getItem(CLE_ROLES);
    if (!brut) {
      return [];
    }
    const roles: unknown = JSON.parse(brut);
    return Array.isArray(roles) ? roles.filter((r): r is string => typeof r === 'string') : [];
  } catch {
    return [];
  }
}

/**
 * Authentification de l'espace etudiant : stocke le jeton JWT et le profil
 * renvoyes par POST /api/auth/login, et l'expose aux guards et a l'intercepteur.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _token = signal<string | null>(localStorage.getItem(CLE_TOKEN));
  private readonly _username = signal<string | null>(localStorage.getItem(CLE_USERNAME));
  private readonly _roles = signal<string[]>(lireRoles());

  readonly token = this._token.asReadonly();
  readonly username = this._username.asReadonly();
  readonly roles = this._roles.asReadonly();
  readonly estConnecte = computed(() => this._token() !== null);

  connexion(identifiants: Identifiants): Observable<ReponseConnexion> {
    return this.http
      .post<ReponseConnexion>(`${environment.apiUrl}/auth/login`, identifiants)
      .pipe(tap((reponse) => this.enregistrer(reponse)));
  }

  /** Deconnexion complete : efface la session et revient sur la page de connexion. */
  deconnexion(): void {
    this.viderSession();
    void this.router.navigate(['/login']);
  }

  /** Efface la session sans naviguer (utilise par l'intercepteur sur un 401). */
  viderSession(): void {
    localStorage.removeItem(CLE_TOKEN);
    localStorage.removeItem(CLE_USERNAME);
    localStorage.removeItem(CLE_ROLES);
    this._token.set(null);
    this._username.set(null);
    this._roles.set([]);
  }

  private enregistrer(reponse: ReponseConnexion): void {
    localStorage.setItem(CLE_TOKEN, reponse.token);
    localStorage.setItem(CLE_USERNAME, reponse.username);
    localStorage.setItem(CLE_ROLES, JSON.stringify(reponse.roles));
    this._token.set(reponse.token);
    this._username.set(reponse.username);
    this._roles.set(reponse.roles);
  }
}
