import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { NomenclatureDTO } from '../models/nomenclature.model';

@Injectable({ providedIn: 'root' })
export class NomenclatureService {
  private readonly PATH = '/nomenclatures';

  constructor(private apiService: ApiService) {}

  /** Tous les éléments d'une version (arbre complet, sans pagination) */
  getByVersion(versionPublicId: string): Observable<NomenclatureDTO[]> {
    return this.apiService.get<NomenclatureDTO[]>(`${this.PATH}/version/${versionPublicId}`);
  }

  /** Éléments par niveau dans une version donnée */
  getByVersionAndNiveau(versionPublicId: string, niveau: number): Observable<NomenclatureDTO[]> {
    return this.apiService.get<NomenclatureDTO[]>(
      `${this.PATH}/version/${versionPublicId}/niveau/${niveau}`
    );
  }

  /** Chapitres de la version ACTIVE — utilisé par le formulaire Saisie */
  getByActiveVersionAndNiveau(niveau: number): Observable<NomenclatureDTO[]> {
    return this.apiService.get<NomenclatureDTO[]>(`${this.PATH}/active/niveau/${niveau}`);
  }

  /** Enfants directs d'un nœud */
  getChildren(parentPublicId: string): Observable<NomenclatureDTO[]> {
    return this.apiService.get<NomenclatureDTO[]>(`${this.PATH}/${parentPublicId}/children`);
  }

  getOne(publicId: string): Observable<NomenclatureDTO> {
    return this.apiService.get<NomenclatureDTO>(`${this.PATH}/${publicId}`);
  }

  create(data: Partial<NomenclatureDTO>): Observable<NomenclatureDTO> {
    return this.apiService.post<NomenclatureDTO>(this.PATH, data);
  }

  update(publicId: string, data: Partial<NomenclatureDTO>): Observable<NomenclatureDTO> {
    return this.apiService.put<NomenclatureDTO>(`${this.PATH}/${publicId}`, data);
  }

  delete(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${publicId}`);
  }
}

