import { Injectable } from '@angular/core';
import { ApiService, QueryParams } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { CompteReserveDTO, OperationCompteDTO, TypeOperation } from '../models/compte-reserve.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({ providedIn: 'root' })
export class CompteReserveService {
  private readonly PATH = '/compte-reserve';

  constructor(private apiService: ApiService) {}

  getCompte(exerciceId: string): Observable<CompteReserveDTO> {
    return this.apiService.get<CompteReserveDTO>(`${this.PATH}/${exerciceId}`);
  }

  getReleve(exerciceId: string, page: number = 0, size: number = 20, statutCode?: string): Observable<Page<OperationCompteDTO>> {
    const params: QueryParams = { page, size };
    if (statutCode) params['statutCode'] = statutCode;
    return this.apiService.get<Page<OperationCompteDTO>>(
      `${this.PATH}/${exerciceId}/releve`,
      params
    );
  }

  getHistorique(
    exerciceId: string,
    page: number = 0,
    size: number = 20,
    dateDebut?: string,
    dateFin?: string,
    type?: TypeOperation,
    statutCode?: string
  ): Observable<Page<OperationCompteDTO>> {
    const params: QueryParams = { page: page.toString(), size: size.toString() };
    if (dateDebut) params['dateDebut'] = dateDebut;
    if (dateFin)   params['dateFin']   = dateFin;
    if (type) params['type'] = type;
    if (statutCode) params['statutCode'] = statutCode;
    
    return this.apiService.get<Page<OperationCompteDTO>>(
      `${this.PATH}/${exerciceId}/historique`,
      params
    );
  }

  creerOperation(exerciceId: string, dto: OperationCompteDTO): Observable<OperationCompteDTO> {
    return this.apiService.post<OperationCompteDTO>(`${this.PATH}/${exerciceId}/operations`, dto);
  }

  modifierOperation(publicId: string, dto: OperationCompteDTO): Observable<OperationCompteDTO> {
    return this.apiService.put<OperationCompteDTO>(`${this.PATH}/operations/${publicId}`, dto);
  }

  supprimerOperation(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/operations/${publicId}`);
  }

  soumettreOperations(publicIds: string[]): Observable<void> {
    return this.apiService.post<void>(`${this.PATH}/operations/submit`, publicIds);
  }

  validerOperations(publicIds: string[]): Observable<void> {
    return this.apiService.post<void>(`${this.PATH}/operations/validate`, publicIds);
  }

  rejeterOperations(publicIds: string[], motif?: string): Observable<void> {
    return this.apiService.post<void>(`${this.PATH}/operations/reject`, { publicIds, motif });
  }
}

