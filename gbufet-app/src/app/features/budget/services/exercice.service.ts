import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { ExerciceBudgetaireDTO } from '../models/exercice.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({
  providedIn: 'root'
})
export class ExerciceService {
  private readonly PATH = '/exercices';

  constructor(private apiService: ApiService) {}

  getAll(page: number = 0, size: number = 20): Observable<Page<ExerciceBudgetaireDTO>> {
    return this.apiService.get<Page<ExerciceBudgetaireDTO>>(this.PATH, { page, size });
  }

  getOne(publicId: string): Observable<ExerciceBudgetaireDTO> {
    return this.apiService.get<ExerciceBudgetaireDTO>(`${this.PATH}/${publicId}`);
  }

  create(data: ExerciceBudgetaireDTO): Observable<ExerciceBudgetaireDTO> {
    return this.apiService.post<ExerciceBudgetaireDTO>(this.PATH, data);
  }

  update(publicId: string, data: ExerciceBudgetaireDTO): Observable<ExerciceBudgetaireDTO> {
    return this.apiService.put<ExerciceBudgetaireDTO>(`${this.PATH}/${publicId}`, data);
  }

  toggleSaisie(publicId: string, ouvert: boolean): Observable<ExerciceBudgetaireDTO> {
    return this.apiService.patch<ExerciceBudgetaireDTO>(`${this.PATH}/${publicId}/saisie`, { ouvert });
  }

  /** Clôture définitive de l'exercice par l'OD (visas posés, plus aucun dossier en cours). */
  cloturer(publicId: string): Observable<ExerciceBudgetaireDTO> {
    return this.apiService.patch<ExerciceBudgetaireDTO>(`${this.PATH}/${publicId}/cloturer`, null);
  }
}

