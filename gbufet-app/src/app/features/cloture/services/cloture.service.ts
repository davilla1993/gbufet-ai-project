import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../shared/services/api.service';
import { EtatClotureDTO, NatureVisa } from '../models/cloture.model';

/** Clôtures à plusieurs visas : état d'un exercice, visas du CDFM et du TGE. */
@Injectable({ providedIn: 'root' })
export class ClotureService {
  private readonly api = inject(ApiService);
  private readonly PATH = '/clotures';

  getEtat(exercicePublicId: string): Observable<EtatClotureDTO> {
    return this.api.get<EtatClotureDTO>(`${this.PATH}/exercices/${exercicePublicId}`);
  }

  viserTrimestre(trimestrePublicId: string): Observable<void> {
    return this.api.post<void>(`${this.PATH}/trimestres/${trimestrePublicId}/visa`, null);
  }

  retirerVisaTrimestre(trimestrePublicId: string): Observable<void> {
    return this.api.delete<void>(`${this.PATH}/trimestres/${trimestrePublicId}/visa`);
  }

  viserExercice(exercicePublicId: string, nature: NatureVisa): Observable<void> {
    return this.api.post<void>(`${this.PATH}/exercices/${exercicePublicId}/${this.segment(nature)}`, null);
  }

  retirerVisaExercice(exercicePublicId: string, nature: NatureVisa): Observable<void> {
    return this.api.delete<void>(`${this.PATH}/exercices/${exercicePublicId}/${this.segment(nature)}`);
  }

  private segment(nature: NatureVisa): string {
    return nature === 'BUDGET' ? 'visa-budget' : 'visa-compte';
  }
}
