import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, QueryParams } from '../../shared/services/api.service';
import { Page } from '../../shared/models/pagination.model';
import { AmenagementBudgetaireDTO } from '../models/amenagement.model';

@Injectable({ providedIn: 'root' })
export class AmenagementService {
  private readonly PATH = '/amenagements';

  constructor(private api: ApiService) {}

  creer(dto: AmenagementBudgetaireDTO): Observable<AmenagementBudgetaireDTO> {
    return this.api.post<AmenagementBudgetaireDTO>(this.PATH, dto);
  }

  getAll(exercicePublicId: string, type?: string, statut?: string, page = 0, size = 50): Observable<Page<AmenagementBudgetaireDTO>> {
    const params: QueryParams = { exercicePublicId, page, size };
    if (type) params['type'] = type;
    if (statut) params['statut'] = statut;
    return this.api.get<Page<AmenagementBudgetaireDTO>>(this.PATH, params);
  }

  approuver(publicId: string): Observable<void> {
    return this.api.patch<void>(`${this.PATH}/${publicId}/approuver`, {});
  }

  rejeter(publicId: string, motif: string): Observable<void> {
    return this.api.patch<void>(`${this.PATH}/${publicId}/rejeter`, { motif });
  }
}