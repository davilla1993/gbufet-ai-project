import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { NomenclatureVersionDTO } from '../models/nomenclature-version.model';

@Injectable({ providedIn: 'root' })
export class NomenclatureVersionService {
  private readonly PATH = '/nomenclature-versions';

  constructor(private api: ApiService) {}

  getAll(): Observable<NomenclatureVersionDTO[]> {
    return this.api.get<NomenclatureVersionDTO[]>(this.PATH);
  }

  getActive(): Observable<NomenclatureVersionDTO> {
    return this.api.get<NomenclatureVersionDTO>(`${this.PATH}/active`);
  }

  create(data: Partial<NomenclatureVersionDTO>): Observable<NomenclatureVersionDTO> {
    return this.api.post<NomenclatureVersionDTO>(this.PATH, data);
  }

  duplicate(sourcePublicId: string, data: Partial<NomenclatureVersionDTO>): Observable<NomenclatureVersionDTO> {
    return this.api.post<NomenclatureVersionDTO>(`${this.PATH}/${sourcePublicId}/duplicate`, data);
  }

  activate(publicId: string): Observable<NomenclatureVersionDTO> {
    return this.api.patch<NomenclatureVersionDTO>(`${this.PATH}/${publicId}/activate`, {});
  }
}

