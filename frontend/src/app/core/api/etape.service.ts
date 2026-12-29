import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Etape } from '../models';

@Injectable({ providedIn: 'root' })
export class EtapeService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/stages`;
  private readonly urlEtapes = `${environment.apiUrl}/etapes`;

  /** GET /api/stages/{id}/etapes */
  etapes(idStage: number): Observable<Etape[]> {
    return this.http.get<Etape[]>(`${this.url}/${idStage}/etapes`);
  }

  /** PUT /api/etapes/{id}/soumettre : declare l'etape terminee pour validation. */
  soumettre(idEtape: number): Observable<Etape> {
    return this.http.put<Etape>(`${this.urlEtapes}/${idEtape}/soumettre`, null);
  }
}
