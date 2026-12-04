import { Injectable } from '@angular/core';
import { ApiService } from '../../shared/services/api.service';
import { Observable } from 'rxjs';
import { PosteDTO } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class PosteService {
  private readonly PATH = '/postes';

  constructor(private apiService: ApiService) {}

  getAll(): Observable<PosteDTO[]> {
    return this.apiService.get<PosteDTO[]>(this.PATH);
  }

  getOne(publicId: string): Observable<PosteDTO> {
    return this.apiService.get<PosteDTO>(`${this.PATH}/${publicId}`);
  }

  create(data: PosteDTO): Observable<PosteDTO> {
    return this.apiService.post<PosteDTO>(this.PATH, data);
  }

  update(publicId: string, data: PosteDTO): Observable<PosteDTO> {
    return this.apiService.put<PosteDTO>(`${this.PATH}/${publicId}`, data);
  }

  delete(publicId: string): Observable<void> {
    return this.apiService.delete<void>(`${this.PATH}/${publicId}`);
  }
}

