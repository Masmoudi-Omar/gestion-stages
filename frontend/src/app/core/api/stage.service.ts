import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Stage } from '../models';

@Injectable({ providedIn: 'root' })
export class StageService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/stages`;

  /** GET /api/stages : historique de l'etudiant connecte, du plus recent au plus ancien. */
  mesStages(): Observable<Stage[]> {
    return this.http.get<Stage[]>(this.url);
  }

  /** GET /api/stages/{id} : detail d'un stage appartenant a l'etudiant connecte. */
  stage(id: number): Observable<Stage> {
    return this.http.get<Stage>(`${this.url}/${id}`);
  }
}
