import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';

export type TrimestreStatut = 'INACTIF' | 'OUVERT' | 'CLOTURE';

export interface TrimestreDTO {
  publicId: string;
  libelle: string;
  annee: number;
  statut: TrimestreStatut;
}

@Injectable({
  providedIn: 'root'
})
export class TrimestreService {
  private readonly PATH = '/trimestres';

  constructor(private apiService: ApiService) {}

  getByAnnee(annee: number): Observable<TrimestreDTO[]> {
    return this.apiService.get<TrimestreDTO[]>(`${this.PATH}/annee/${annee}`);
  }

  ouvrirTrimestre(publicId: string): Observable<TrimestreDTO> {
    return this.apiService.patch<TrimestreDTO>(`${this.PATH}/${publicId}/ouvrir`, null);
  }

  cloturerTrimestre(publicId: string): Observable<TrimestreDTO> {
    return this.apiService.patch<TrimestreDTO>(`${this.PATH}/${publicId}/cloturer`, null);
  }
}