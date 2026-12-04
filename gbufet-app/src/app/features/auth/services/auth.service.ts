import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { ToastService } from '../../../core/services/toast.service';
import { Observable, catchError, map, of } from 'rxjs';
import { ApiService } from '../../shared/services/api.service';
import { environment }from '../../../../environments/environment';

export interface AuthUser {
  publicId: string;
  username: string;
  fullName: string;
  email: string;
  role: string;
  directionPublicId?: string;
  directionCode?: string;
  /** Permissions du profil actif uniquement (fournies par le serveur). */
  permissions: string[];
  profilActif: ProfilDTO | null;
  /** Profil principal puis profil additionnel éventuel. */
  profilsDisponibles: ProfilDTO[];
}

export interface ProfilDTO {
  publicId: string;
  nom: string;
  libelle: string;
}

export interface UserProfile {
  publicId: string;
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  role: string;
  profilActif?: ProfilDTO;
  matricule?: string;
  phoneNumber?: string;
  directionCode?: string;
  directionName?: string;
  posteLibelle?: string;
}

export interface AuthResponseDTO {
  publicId?: string;
  username?: string;
  firstName?: string;
  lastName?: string;
  email?: string;
  role?: string;
  directionPublicId?: string;
  directionCode?: string;
  permissions?: string[];
  profilActif?: ProfilDTO;
  profilsDisponibles?: ProfilDTO[];
  firstLogin?: boolean;
  requiresMfa?: boolean;
  tempToken?: string;
  maskedEmail?: string;
  ttlMinutes?: number;
  resendCooldownSeconds?: number;
}


/**
 * Le JWT est dans un cookie HttpOnly posé par le serveur : ce service ne le voit jamais.
 * Le navigateur le joint aux appels de l'API (credentialsInterceptor) ; le profil affiché
 * vient des réponses du serveur, et de GET /auth/me au chargement de l'application.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API_URL = environment.apiUrl;

  currentUser          = signal<AuthUser | null>(null);
  isAuthenticated      = signal<boolean>(false);
  needsPasswordReset   = signal<boolean>(false);
  pendingMfaToken      = signal<string | null>(null);
  pendingMfaEmail      = signal<string | null>(null);
  pendingMfaTtl        = signal<number>(5);
  pendingMfaResendCooldown = signal<number>(60);

  constructor(private http: HttpClient, private api: ApiService, private router: Router, private toast: ToastService) {}

  // ── Restauration de session au chargement (avant le routage) ──────────────

  /** Session encore ouverte si le cookie est valide ; sinon l'utilisateur reste déconnecté. */
  restoreSession(): Observable<void> {
    return this.http.get<AuthResponseDTO>(`${this.API_URL}/auth/me`).pipe(
      map(response => this.applyAuthResponse(response)),
      catchError(() => of(undefined))
    );
  }

  // ── Authentification ───────────────────────────────────────────────────────

  login(username: string, password: string): Observable<{ firstLogin: boolean; requiresMfa: boolean }> {
    return this.http
      .post<AuthResponseDTO>(`${this.API_URL}/auth/login`, { username, password })
      .pipe(map(response => {
        if (response.requiresMfa) {
          this.pendingMfaToken.set(response.tempToken ?? null);
          this.pendingMfaEmail.set(response.maskedEmail ?? null);
          this.pendingMfaTtl.set(response.ttlMinutes ?? 5);
          this.pendingMfaResendCooldown.set(response.resendCooldownSeconds ?? 60);
          return { firstLogin: false, requiresMfa: true };
        }
        this.applyAuthResponse(response);
        return { firstLogin: response.firstLogin === true, requiresMfa: false };
      }));
  }

  completeLogin(response: AuthResponseDTO): void {
    this.applyAuthResponse(response);
  }

  private applyAuthResponse(response: AuthResponseDTO): void {
    this.currentUser.set({
      publicId:          response.publicId!,
      username:          response.username!,
      fullName:          `${response.firstName} ${response.lastName}`,
      email:             response.email!,
      role:              response.role!,
      directionPublicId: response.directionPublicId,
      directionCode:     response.directionCode,
      permissions:       response.permissions ?? [],
      profilActif:       response.profilActif ?? null,
      profilsDisponibles: response.profilsDisponibles ?? [],
    });
    this.isAuthenticated.set(true);
    this.needsPasswordReset.set(response.firstLogin === true);
    this.pendingMfaToken.set(null);
    this.pendingMfaEmail.set(null);
    this.pendingMfaTtl.set(5);
    this.pendingMfaResendCooldown.set(60);
  }

  /** Le serveur exige le remplacement du mot de passe provisoire (ex. session restaurée après rechargement). */
  requirePasswordChange(): void {
    this.needsPasswordReset.set(true);
    this.router.navigate(['/auth/set-password']);
  }

  /**
   * Déconnexion volontaire : le serveur efface le cookie et révoque le jeton
   * (sessions ouvertes sur d'autres postes comprises).
   */
  logout(): void {
    this.clearSession();
    this.http.post<void>(`${this.API_URL}/auth/logout`, {})
      .subscribe({
        // 401 : session déjà fermée côté serveur, rien à signaler.
        error: (err: HttpErrorResponse) => {
          if (err.status === 401) return;
          this.toast.show(
            'Vous êtes déconnecté de cet écran, mais la session n\'a peut-être pas été fermée sur le serveur. '
            + 'Si vous êtes sur un poste partagé, fermez le navigateur.', 'warning');
        }
      });
  }

  /** Fin de session locale, sans appel serveur (jeton refusé, expiré ou révoqué). */
  clearSession(): void {
    this.currentUser.set(null);
    this.isAuthenticated.set(false);
    this.needsPasswordReset.set(false);
    this.router.navigate(['/login']);
  }

  getProfile(): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.API_URL}/auth/me`);
  }

  /** Le serveur révoque l'ancien jeton et pose le nouveau dans le cookie. */
  setPassword(newPassword: string): Observable<void> {
    return this.http.post<AuthResponseDTO>(`${this.API_URL}/auth/set-password`, { newPassword })
      .pipe(map(response => this.applyAuthResponse(response)));
  }

  /** Le serveur révoque l'ancien jeton et pose le nouveau dans le cookie. */
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.patch<AuthResponseDTO>(`${this.API_URL}/auth/change-password`, { currentPassword, newPassword })
      .pipe(map(response => this.applyAuthResponse(response)));
  }

  /**
   * Bascule vers un profil de l'utilisateur. Le serveur contrôle le droit, réémet le cookie
   * et renvoie le profil complet : rien n'est déduit côté client.
   */
  changerProfil(profilPublicId: string): Observable<void> {
    return this.api.post<AuthResponseDTO>('/auth/profil-actif', { profilPublicId })
      .pipe(map(response => this.applyAuthResponse(response)));
  }

  // ── Utilitaires ───────────────────────────────────────────────────────────

  hasPermission(permission: string): boolean {
    return this.currentUser()?.permissions.includes(permission) ?? false;
  }
}
