import { Injectable } from '@angular/core';
import { ApiService, QueryParams } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { LiquidationDTO } from '../models/liquidation.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({ providedIn: 'root' })
export class LiquidationService {
  private readonly PATH = '/liquidations';

  constructor(private apiService: ApiService) {}

  getAll(page: number = 0, size: number = 20, exerciceId?: string, statut?: string,
         directionId?: string, trimestre?: number, recherche?: string): Observable<Page<LiquidationDTO>> {
    const params: QueryParams = { page, size };
    if (recherche)   params['recherche']   = recherche;
    if (exerciceId)  params['exerciceId']  = exerciceId;
    if (statut)      params['statut']      = statut;
    if (directionId) params['directionId'] = directionId;
    if (trimestre)   params['trimestre']   = trimestre;
    return this.apiService.get<Page<LiquidationDTO>>(this.PATH, params);
  }

  getByLigne(lignePublicId: string): Observable<LiquidationDTO[]> {
    return this.apiService.get<LiquidationDTO[]>(`${this.PATH}/ligne/${lignePublicId}`);
  }

  create(dto: LiquidationDTO): Observable<LiquidationDTO> {
    return this.apiService.post<LiquidationDTO>(this.PATH, dto);
  }

  update(publicId: string, dto: LiquidationDTO): Observable<LiquidationDTO> {
    return this.apiService.put<LiquidationDTO>(`${this.PATH}/${publicId}`, dto);
  }

  delete(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${publicId}`);
  }

  changerStatut(publicId: string, statut: string, motif?: string): Observable<LiquidationDTO> {
    return this.apiService.patch<LiquidationDTO>(`${this.PATH}/${publicId}/statut?statut=${statut}`, motif ? { motif } : {});
  }

  bulkChangerStatut(ids: string[], statut: string): Observable<LiquidationDTO[]> {
    return this.apiService.patch<LiquidationDTO[]>(`${this.PATH}/bulk-statut?statut=${statut}`, ids);
  }

  /** Liquidations en attente d'autorisation de dépassement du solde du compte de réserve (C4T). */
  getDemandesDepassement(exerciceId: string): Observable<LiquidationDTO[]> {
    return this.apiService.get<LiquidationDTO[]>(`${this.PATH}/depassements`, { exerciceId });
  }

  /** Dépassements refusés par le TGE (C4R), les plus récents d'abord. */
  getDepassementsRefuses(exerciceId: string): Observable<LiquidationDTO[]> {
    return this.apiService.get<LiquidationDTO[]>(`${this.PATH}/depassements/refuses`, { exerciceId });
  }
}

