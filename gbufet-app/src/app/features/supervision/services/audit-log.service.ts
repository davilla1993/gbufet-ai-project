import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService, QueryParams } from '../../shared/services/api.service';
import { Page } from '../../shared/models/pagination.model';
import { AuditLogDTO, AuditStatsDTO } from '../models/audit-log.model';

export interface AuditFilters {
  page?:       number;
  size?:       number;
  dateDebut?:  string;
  dateFin?:    string;
  status?:     string;
  entityType?: string;
  action?:     string;
  username?:   string;
}

@Injectable({ providedIn: 'root' })
export class AuditLogService {
  private readonly PATH = '/audit-logs';

  constructor(private apiService: ApiService) {}

  getAll(filters: AuditFilters): Observable<Page<AuditLogDTO>> {
    // Supprimer les clés vides pour ne pas envoyer de params inutiles
    const params: QueryParams = {};
    (Object.keys(filters) as (keyof AuditFilters)[]).forEach(k => {
      const v = filters[k];
      if (v !== null && v !== undefined && v !== '') params[k] = v;
    });
    return this.apiService.get<Page<AuditLogDTO>>(this.PATH, params);
  }

  /** Synthèse de tout le journal (tableau de bord de l'auditeur). */
  getStats(): Observable<AuditStatsDTO> {
    return this.apiService.get<AuditStatsDTO>(`${this.PATH}/stats`);
  }
}

