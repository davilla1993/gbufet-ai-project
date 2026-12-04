import { Injectable } from '@angular/core';
import { ApiService, QueryParams } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { LigneBudgetaireCreateDTO, LigneBudgetaireDTO, LigneHistoriqueDTO } from '../models/ligne-budgetaire.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({
  providedIn: 'root'
})
export class LigneBudgetaireService {
  private readonly PATH = '/lignes-budgetaires';

  constructor(private apiService: ApiService) {}

  getByExercice(exercicePublicId: string, page: number = 0, size: number = 20, directionPublicId?: string): Observable<Page<LigneBudgetaireDTO>> {
    const params: QueryParams = { page, size };
    if (directionPublicId) params['directionPublicId'] = directionPublicId;
    return this.apiService.get<Page<LigneBudgetaireDTO>>(`${this.PATH}/exercice/${exercicePublicId}`, params);
  }

  create(data: LigneBudgetaireDTO): Observable<LigneBudgetaireDTO> {
    return this.apiService.post<LigneBudgetaireDTO>(this.PATH, data);
  }

  createBulk(data: LigneBudgetaireCreateDTO[]): Observable<LigneBudgetaireDTO[]> {
    return this.apiService.post<LigneBudgetaireDTO[]>(`${this.PATH}/bulk`, data);
  }

  update(publicId: string, data: LigneBudgetaireDTO): Observable<LigneBudgetaireDTO> {
    return this.apiService.put<LigneBudgetaireDTO>(`${this.PATH}/${publicId}`, data);
  }

  changerStatut(publicId: string, statut: string, motif?: string): Observable<void> {
    // Statut et motif voyagent dans le corps : un motif dans l'URL finirait dans les journaux d'accès
    return this.apiService.patch<void>(`${this.PATH}/${publicId}/statut`, motif ? { statut, motif } : { statut });
  }

  bulkChangerStatut(publicIds: string[], statut: string): Observable<void> {
    return this.apiService.patch<void>(`${this.PATH}/bulk-statut?statut=${statut}`, publicIds);
  }

  /** Correction d'une ligne rejetée : crée une nouvelle ligne au statut D1, liée à la ligne d'origine. */
  corrigerRejet(publicId: string, data: LigneBudgetaireDTO): Observable<LigneBudgetaireDTO> {
    return this.apiService.post<LigneBudgetaireDTO>(`${this.PATH}/${publicId}/correction`, data);
  }

  /** Historique de la ligne (élaboration), dans l'ordre chronologique. */
  getHistorique(publicId: string): Observable<LigneHistoriqueDTO[]> {
    return this.apiService.get<LigneHistoriqueDTO[]>(`${this.PATH}/${publicId}/historique`);
  }

  delete(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${publicId}`);
  }

  getSumAnnuelle(directionId: string, exerciceId: string, statusCodes: string[]): Observable<number> {
    return this.apiService.get<number>(`${this.PATH}/sum-annuelle`, { directionId, exerciceId, statusCodes: statusCodes.join(',') });
  }

  getSumTrimestre(directionId: string, exerciceId: string, trimestreId: string, statusCodes: string[]): Observable<number> {
    return this.apiService.get<number>(`${this.PATH}/sum-trimestre`, { directionId, exerciceId, trimestreId, statusCodes: statusCodes.join(',') });
  }
}

