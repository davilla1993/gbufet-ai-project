import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../shared/services/api.service';
import { AuthResponseDTO } from './auth.service';

export interface TwoFaStatus { enabled: boolean; }

@Injectable({ providedIn: 'root' })
export class TwoFaService {

  constructor(private api: ApiService) {}

  getStatus(): Observable<TwoFaStatus> {
    return this.api.get<TwoFaStatus>('/admin/2fa/status');
  }

  toggle(enabled: boolean): Observable<TwoFaStatus> {
    return this.api.patch<TwoFaStatus>('/admin/2fa/toggle', { enabled });
  }

  verify(tempToken: string, code: string): Observable<AuthResponseDTO> {
    return this.api.post<AuthResponseDTO>('/auth/verify-2fa', { tempToken, code });
  }

  resend(tempToken: string): Observable<void> {
    return this.api.post<void>('/auth/resend-otp', { tempToken });
  }
}