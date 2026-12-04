import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder } from '@angular/forms';
import { Observable, debounceTime, tap } from 'rxjs';
import { AuthService } from '../../auth/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { escapeHtml } from '../../shared/utils/escape-html';
import { DirectionDTO } from '../models/direction.model';
import { PosteDTO, RoleDTO, UserCreateDTO, UserDTO, UserFilters, UserUpdateDTO } from '../models/user.model';
import { DirectionService } from './direction.service';
import { PosteService } from './poste.service';
import { RoleService } from './role.service';
import { UserService } from './user.service';
import { estPropreCompte } from '../components/users/users-regles';

/**
 * État et actions de l'écran Utilisateurs (liste, filtres, pagination, référentiels, confirmations,
 * réinitialisation du mot de passe, enregistrement). Fourni par le composant de l'écran (providers).
 * Les règles pures sont dans users-regles.ts ; le formulaire de saisie est dans user-form.
 */
@Injectable()
export class UsersEcranService {
  private readonly userService = inject(UserService);
  private readonly directionService = inject(DirectionService);
  private readonly roleService = inject(RoleService);
  private readonly posteService = inject(PosteService);
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);

  // ── Liste, pagination et référentiels ─────────────────────────────────────
  readonly users = signal<UserDTO[]>([]);
  readonly directions = signal<DirectionDTO[]>([]);
  readonly roles = signal<RoleDTO[]>([]);
  readonly postes = signal<PosteDTO[]>([]);
  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);
  readonly loading = signal(false);

  /** Recherche et filtres de la liste, appliqués automatiquement (recherche après une courte pause de frappe). */
  readonly filterForm = this.fb.group({ search: [''], rolePublicId: [''], directionPublicId: [''], etat: [''] });

  // ── Confirmation générique et réinitialisation du mot de passe ────────────
  readonly confirmModal = signal<{ title: string; message: string; action: () => void } | null>(null);
  // Le provisoire part par email à l'agent, jamais affiché ici
  readonly resetModalUser = signal<UserDTO | null>(null);
  readonly resetSentTo = signal<string | null>(null);
  readonly resetLoading = signal(false);
  readonly resetError = signal<string | null>(null);

  init(): void {
    this.filterForm.valueChanges
      .pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.charger(0));

    this.charger(0);
    this.directionService.getAll().subscribe({ next: (data) => this.directions.set(data) });
    this.roleService.getAll().subscribe({ next: (data) => this.roles.set(data) });
    this.posteService.getAll().subscribe({ next: (data) => this.postes.set(data) });
  }

  charger(page: number): void {
    this.loading.set(true);
    this.userService.getAll(page, 20, this.filterForm.value as UserFilters).subscribe({
      next: (data) => {
        this.users.set(data.content || []);
        this.currentPage.set(data.page.number || 0);
        this.totalPages.set(data.page.totalPages || 0);
        this.totalElements.set(data.page.totalElements || 0);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
      }
    });
  }

  get hasFilters(): boolean {
    return Object.values(this.filterForm.value).some(v => !!v);
  }

  resetFilters(): void {
    this.filterForm.reset({ search: '', rolePublicId: '', directionPublicId: '', etat: '' });
  }

  estPropreCompte(user: UserDTO): boolean {
    return estPropreCompte(user, this.authService.currentUser()?.publicId);
  }

  // ── Enregistrement (création et modification : un seul appel chacune) ─────
  /** Le serveur contrôle profil et rôles ensemble, rien n'est modifié en cas de refus. */
  modifier(publicId: string, data: UserUpdateDTO): Observable<UserDTO> {
    return this.userService.update(publicId, data).pipe(tap(() => {
      this.charger(this.currentPage());
      this.toastService.show('Utilisateur mis à jour avec succès.', 'success');
    }));
  }

  /** Compte et rôles additionnels créés ensemble, rien n'est créé en cas de refus. */
  creer(data: UserCreateDTO): Observable<UserDTO> {
    return this.userService.create(data).pipe(tap(() => {
      this.charger(0);
      this.toastService.show(`Compte créé. Le mot de passe provisoire a été envoyé à ${data.email}.`, 'success');
    }));
  }

  // ── Actions confirmées ────────────────────────────────────────────────────
  confirmer(title: string, message: string, action: () => void): void {
    this.confirmModal.set({ title, message, action });
  }

  toggleStatus(user: UserDTO): void {
    const action = user.active ? 'bloquer' : 'débloquer';
    const actionLabel = user.active ? 'Bloquer' : 'Débloquer';
    this.confirmer(
      `${actionLabel} l'utilisateur`,
      `Vous êtes sur le point de <strong>${action}</strong> le compte de <strong>${escapeHtml(`${user.firstName} ${user.lastName}`)}</strong>. ${user.active ? 'L\'utilisateur ne pourra plus se connecter.' : 'L\'utilisateur pourra à nouveau se connecter.'}`,
      () => this.doToggleStatus(user));
  }

  private doToggleStatus(user: UserDTO): void {
    this.userService.toggleStatus(user.publicId).subscribe({
      next: () => this.charger(this.currentPage()),
      error: (err: HttpErrorResponse) => this.toastService.show(err?.error?.message || "Erreur lors du changement d'état du compte.", 'error')
    });
  }

  unlock(user: UserDTO): void {
    this.confirmer(
      'Déverrouiller le compte',
      `Le compte de <strong>${escapeHtml(`${user.firstName} ${user.lastName}`)}</strong> est verrouillé après plusieurs mots de passe incorrects. Le déverrouiller permet une nouvelle connexion immédiatement. Assurez-vous que c'est bien l'agent qui le demande.`,
      () => this.doUnlock(user));
  }

  private doUnlock(user: UserDTO): void {
    this.userService.unlock(user.publicId).subscribe({
      next: () => {
        this.charger(this.currentPage());
        this.toastService.show(`Compte de ${user.firstName} ${user.lastName} déverrouillé.`, 'success');
      },
      error: (err: HttpErrorResponse) => this.toastService.show(err?.error?.message || 'Erreur lors du déverrouillage du compte.', 'error')
    });
  }

  // ── Réinitialisation du mot de passe ──────────────────────────────────────
  openResetModal(user: UserDTO): void {
    this.resetModalUser.set(user);
    this.resetSentTo.set(null);
    this.resetError.set(null);
  }

  closeResetModal(): void {
    this.resetModalUser.set(null);
    this.resetSentTo.set(null);
    this.resetError.set(null);
  }

  confirmReset(): void {
    const user = this.resetModalUser();
    if (!user) return;
    this.resetLoading.set(true);
    this.resetError.set(null);
    this.userService.resetPassword(user.publicId).subscribe({
      next: ({ sentTo }) => {
        this.resetSentTo.set(sentTo);
        this.resetLoading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.resetError.set(err?.error?.message || 'Erreur lors de la réinitialisation du mot de passe.');
        this.resetLoading.set(false);
      }
    });
  }
}
