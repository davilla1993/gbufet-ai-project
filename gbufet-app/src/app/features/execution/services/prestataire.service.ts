import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { PrestaireDTO } from '../models/prestataire.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({
  providedIn: 'root'
})
export class PrestaireService {
  private readonly PATH = '/prestataires';

  constructor(private apiService: ApiService) {}

  getAll(page: number = 0, size: number = 20): Observable<Page<PrestaireDTO>> {
    return this.apiService.get<Page<PrestaireDTO>>(this.PATH, { page, size });
  }

  /** Prestataires proposables sur un nouveau dossier : actifs, non supprimés, triés par nom. */
  getActifs(): Observable<PrestaireDTO[]> {
    return this.apiService.get<PrestaireDTO[]>(`${this.PATH}/actifs`);
  }

  getOne(publicId: string): Observable<PrestaireDTO> {
    return this.apiService.get<PrestaireDTO>(`${this.PATH}/${publicId}`);
  }

  create(data: PrestaireDTO): Observable<PrestaireDTO> {
    return this.apiService.post<PrestaireDTO>(this.PATH, data);
  }

  update(publicId: string, data: PrestaireDTO): Observable<PrestaireDTO> {
    return this.apiService.put<PrestaireDTO>(`${this.PATH}/${publicId}`, data);
  }

  delete(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${publicId}`);
  }
}

