import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { UserDTO, UserCreateDTO, UserUpdateDTO, UserFilters } from '../models/user.model';
import { Page } from '../../shared/models/pagination.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private readonly PATH = '/users';

  constructor(private apiService: ApiService) {}

  /** sort : tri du serveur, ex. 'createdAt,desc' (par défaut : nom, prénom). */
  getAll(page: number = 0, size: number = 20, filters: UserFilters = {}, sort?: string): Observable<Page<UserDTO>> {
    const params: Record<string, string | number> = { page, size };
    for (const [key, value] of Object.entries(filters)) {
      if (value?.trim()) params[key] = value.trim();
    }
    if (sort) params['sort'] = sort;
    return this.apiService.get<Page<UserDTO>>(this.PATH, params);
  }

  create(data: UserCreateDTO): Observable<UserDTO> {
    return this.apiService.post<UserDTO>(this.PATH, data);
  }

  update(publicId: string, data: UserUpdateDTO): Observable<UserDTO> {
    return this.apiService.put<UserDTO>(`${this.PATH}/${publicId}`, data);
  }

  toggleStatus(publicId: string): Observable<void> {
    return this.apiService.patch<void>(`${this.PATH}/${publicId}/toggle-status`, {});
  }

  unlock(publicId: string): Observable<void> {
    return this.apiService.post<void>(`${this.PATH}/${publicId}/unlock`, {});
  }

  /** Le mot de passe provisoire est envoyé par email à l'agent ; la réponse indique seulement l'adresse. */
  resetPassword(publicId: string): Observable<{ sentTo: string }> {
    return this.apiService.post<{ sentTo: string }>(`${this.PATH}/${publicId}/reset-password`, {});
  }
}

