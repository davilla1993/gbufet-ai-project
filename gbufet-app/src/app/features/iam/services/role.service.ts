import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { RoleDTO } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class RoleService {
  private readonly PATH = '/roles';

  constructor(private apiService: ApiService) {}

  getAll(): Observable<RoleDTO[]> {
    return this.apiService.get<RoleDTO[]>(this.PATH);
  }

  toggleStatus(publicId: string): Observable<void> {
    return this.apiService.patch<void>(`${this.PATH}/${publicId}/toggle-status`, {});
  }

  addPermission(rolePublicId: string, permissionPublicId: string): Observable<void> {
    return this.apiService.post<void>(`${this.PATH}/${rolePublicId}/permissions/${permissionPublicId}`, {});
  }

  removePermission(rolePublicId: string, permissionPublicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${rolePublicId}/permissions/${permissionPublicId}`);
  }
}

