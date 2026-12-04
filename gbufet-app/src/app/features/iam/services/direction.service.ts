import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { DirectionDTO } from '../models/direction.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({
  providedIn: 'root'
})
export class DirectionService {
  private readonly PATH = '/directions';

  constructor(private apiService: ApiService) {}

  getAll(): Observable<DirectionDTO[]> {
    return this.apiService.get<DirectionDTO[]>(this.PATH);
  }

  getOne(code: string): Observable<DirectionDTO> {
    return this.apiService.get<DirectionDTO>(`${this.PATH}/${code}`);
  }

  create(data: DirectionDTO): Observable<DirectionDTO> {
    return this.apiService.post<DirectionDTO>(this.PATH, data);
  }

  update(code: string, data: DirectionDTO): Observable<DirectionDTO> {
    return this.apiService.put<DirectionDTO>(`${this.PATH}/${code}`, data);
  }

  delete(code: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${code}`);
  }
}

