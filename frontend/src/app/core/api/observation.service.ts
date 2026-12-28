import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Observation } from '../models';

@Injectable({ providedIn: 'root' })
export class ObservationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/stages`;

  /** GET /api/stages/{id}/observations */
  observations(idStage: number): Observable<Observation[]> {
    return this.http.get<Observation[]>(`${this.url}/${idStage}/observations`);
  }
}
