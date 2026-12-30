import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Livrable, LivrableSaisie } from '../models';

@Injectable({ providedIn: 'root' })
export class LivrableService {
  private readonly http = inject(HttpClient);
  private readonly urlStages = `${environment.apiUrl}/stages`;
  private readonly urlLivrables = `${environment.apiUrl}/livrables`;

  /** GET /api/stages/{id}/livrables */
  livrables(idStage: number): Observable<Livrable[]> {
    return this.http.get<Livrable[]>(`${this.urlStages}/${idStage}/livrables`);
  }

  /** POST /api/livrables */
  ajouter(livrable: LivrableSaisie): Observable<Livrable> {
    return this.http.post<Livrable>(this.urlLivrables, livrable);
  }

  /** PUT /api/livrables/{id} */
  modifier(id: number, livrable: LivrableSaisie): Observable<Livrable> {
    return this.http.put<Livrable>(`${this.urlLivrables}/${id}`, livrable);
  }

  /** DELETE /api/livrables/{id} */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.urlLivrables}/${id}`);
  }
}
