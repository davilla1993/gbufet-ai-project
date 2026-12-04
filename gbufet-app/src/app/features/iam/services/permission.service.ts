import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { PermissionDTO } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class PermissionService {
  private readonly PATH = '/permissions';

  constructor(private apiService: ApiService) {}

  getAll(): Observable<PermissionDTO[]> {
    return this.apiService.get<PermissionDTO[]>(this.PATH);
  }
}

