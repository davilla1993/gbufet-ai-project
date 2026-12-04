import { Component, ElementRef, HostListener, signal, computed, inject, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRouteSnapshot, NavigationEnd, Router, RouterModule } from '@angular/router';
import { ToastService } from '../../core/services/toast.service';
import { LayoutService } from '../../core/services/layout.service';
import { ATraiterService } from '../../core/services/a-traiter.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../../features/auth/services/auth.service';
import { ModaleDirective } from '../../features/shared/components/modale/modale';
import {
  PASSWORD_MIN_LENGTH, PasswordCriteria, PasswordStrength,
  checkPasswordCriteria, isPasswordCompliant, passwordStrength
} from '../../features/shared/validators/password-policy';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [ModaleDirective, CommonModule, FormsModule, RouterModule],
  templateUrl: './header.html',
  styleUrl: './header.scss'
})
export class HeaderComponent {
  private readonly hote = inject(ElementRef<HTMLElement>);
  private readonly declencheurNotif  = viewChild<ElementRef<HTMLButtonElement>>('declencheurNotif');
  private readonly declencheurProfil = viewChild<ElementRef<HTMLButtonElement>>('declencheurProfil');

  /** Échap ferme le panneau ouvert et rend le focus à son bouton. */
  @HostListener('document:keydown.escape')
  fermerPanneauxSurEchap(): void {
    if (this.showProfilePanel()) this.declencheurProfil()?.nativeElement.focus();
    else if (this.showNotifPanel()) this.declencheurNotif()?.nativeElement.focus();
    this.fermerPanneaux();
  }

  /** Un clic hors de l'en-tête ferme les panneaux. */
  @HostListener('document:click', ['$event'])
  fermerPanneauxSurClicExterieur(event: MouseEvent): void {
    if (!this.hote.nativeElement.contains(event.target as Node)) this.fermerPanneaux();
  }

  private fermerPanneaux(): void {
    this.showNotifPanel.set(false);
    this.showProfilePanel.set(false);
  }
  readonly layout = inject(LayoutService);

  // ── Fil d'Ariane : `data.fil` de la route active (app.routes.ts) ───────────
  private readonly routerFil = inject(Router);
  fil = toSignal(
    this.routerFil.events.pipe(
      filter(e => e instanceof NavigationEnd),
      startWith(null),
      map(() => HeaderComponent.filDe(this.routerFil.routerState.snapshot.root)),
    ),
    { initialValue: [] as string[] },
  );

  // ── « À traiter » (cloche) : recalculé à chaque navigation et à l'ouverture du panneau ──
  readonly aTraiter = inject(ATraiterService);
  private readonly rafraichirATraiter = this.routerFil.events.pipe(
    filter(e => e instanceof NavigationEnd),
    startWith(null),
    takeUntilDestroyed(),
  ).subscribe(() => this.aTraiter.rafraichir());

  private static filDe(route: ActivatedRouteSnapshot): string[] {
    let r = route;
    while (r.firstChild) r = r.firstChild;
    return (r.data['fil'] as string[] | undefined) ?? [];
  }

  currentDate = new Date().toLocaleDateString('fr-FR', {
    weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
  });

  showNotifPanel   = signal(false);
  showProfilePanel = signal(false);

  // ── Changement de mot de passe ─────────────────────────────────────────────
  showPasswordModal = signal(false);
  currentPassword   = '';
  newPassword       = '';
  confirmPassword   = '';
  passwordError     = signal<string | null>(null);
  passwordSuccess   = signal(false);
  passwordLoading   = signal(false);

  showCurrentPwd = signal(false);
  showNewPwd     = signal(false);
  showConfirmPwd = signal(false);

  // ── Critères politique mot de passe ───────────────────────────────────────
  readonly minLength = PASSWORD_MIN_LENGTH;

  get criteria(): PasswordCriteria { return checkPasswordCriteria(this.newPassword); }
  get strength(): PasswordStrength { return passwordStrength(this.criteria); }

  // ── Infos utilisateur (depuis le JWT) ──────────────────────────────────────
  user    = computed(() => this.authService.currentUser());
  initials = computed(() => {
    const u = this.authService.currentUser();
    if (!u) return '??';
    const parts = u.fullName.trim().split(' ');
    return parts.length >= 2
      ? (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
      : u.fullName.substring(0, 2).toUpperCase();
  });

  /** Profil actif tel que renvoyé par le serveur. */
  profilLabel = computed(() => this.authService.currentUser()?.profilActif?.libelle ?? '');

  /** Autres profils que celui en cours (le serveur contrôle de toute façon le droit de bascule). */
  autresProfils = computed(() => {
    const u = this.authService.currentUser();
    const actifId = u?.profilActif?.publicId;
    return (u?.profilsDisponibles ?? []).filter(p => p.publicId !== actifId);
  });

  profilChangeLoading = signal(false);

  constructor(
    private authService: AuthService,
    private toast: ToastService,
    private router: Router
  ) {}

  changerProfil(profilPublicId: string, libelle: string) {
    if (this.profilChangeLoading()) return;
    this.profilChangeLoading.set(true);
    this.authService.changerProfil(profilPublicId).subscribe({
      next: () => {
        this.profilChangeLoading.set(false);
        this.showProfilePanel.set(false);
        this.toast.show(`Vous agissez maintenant avec le profil « ${libelle} ».`, 'success');
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.profilChangeLoading.set(false);
        this.toast.show(err?.error?.message ?? 'Changement de profil impossible.', 'error');
      }
    });
  }

  toggleNotifPanel() {
    this.showNotifPanel.update(v => !v);
    if (this.showNotifPanel()) this.aTraiter.rafraichir();
    this.showProfilePanel.set(false);
  }

  toggleProfilePanel() {
    this.showProfilePanel.update(v => !v);
    this.showNotifPanel.set(false);
  }

  openPasswordModal() {
    this.showProfilePanel.set(false);
    this.currentPassword  = '';
    this.newPassword      = '';
    this.confirmPassword  = '';
    this.passwordError.set(null);
    this.passwordSuccess.set(false);
    this.showCurrentPwd.set(false);
    this.showNewPwd.set(false);
    this.showConfirmPwd.set(false);
    this.showPasswordModal.set(true);
  }

  closePasswordModal() {
    this.showPasswordModal.set(false);
  }

  submitPasswordChange() {
    this.passwordError.set(null);

    if (!this.currentPassword) {
      this.passwordError.set('Veuillez saisir votre mot de passe actuel.');
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.passwordError.set('Les nouveaux mots de passe ne correspondent pas.');
      return;
    }
    if (!isPasswordCompliant(this.newPassword)) {
      this.passwordError.set('Le mot de passe ne respecte pas tous les critères requis.');
      return;
    }

    this.passwordLoading.set(true);
    this.authService.changePassword(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.passwordSuccess.set(true);
        this.passwordLoading.set(false);
        // La fenêtre reste ouverte : l'utilisateur la ferme lui-même (focus sur « Fermer »)
        setTimeout(() => document.querySelector<HTMLElement>('.pwd-btn-fermer')?.focus());
      },
      error: (err) => {
        this.passwordError.set(err?.error?.message ?? 'Erreur lors du changement de mot de passe.');
        this.passwordLoading.set(false);
      }
    });
  }

  logout() {
    this.authService.logout();
  }
}