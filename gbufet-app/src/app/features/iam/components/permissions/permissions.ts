import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RoleService } from '../../services/role.service';
import { PermissionService } from '../../services/permission.service';
import { RoleDTO, PermissionDTO, PermissionGroup } from '../../models/user.model';
import { ToastService } from '../../../../core/services/toast.service';
import { grouperParDomaine, normaliser } from './permissions-groupes';

/**
 * Rôles et accès : permissions de chaque rôle métier, accordées ou retirées une à une.
 * ADMIN et AUDITOR ne se modifient pas ici ; les permissions réservées (gestion des comptes,
 * supervision) ne sont pas proposées. Le serveur revérifie chaque changement.
 */
@Component({
  selector: 'app-permissions',
  standalone: true,
  templateUrl: './permissions.html',
  styleUrl: './permissions.scss'
})
export class PermissionsComponent implements OnInit {
  private readonly roleService = inject(RoleService);
  private readonly permissionService = inject(PermissionService);
  private readonly toast = inject(ToastService);

  readonly roles = signal<RoleDTO[]>([]);
  readonly allPermissions = signal<PermissionDTO[]>([]);
  readonly selectedRolePublicId = signal<string | null>(null);
  readonly recherche = signal('');
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  /** Permissions dont le changement est en cours d'envoi (interrupteur bloqué). */
  readonly enCours = signal(new Set<string>());

  /** Permissions qu'un rôle métier peut recevoir (ni gestion des comptes, ni supervision). */
  readonly attribuables = computed(() => this.allPermissions().filter(p => !p.reservee));
  readonly nbReservees = computed(() => this.allPermissions().length - this.attribuables().length);

  readonly selectedRole = computed(() => this.roles().find(r => r.publicId === this.selectedRolePublicId()));
  private readonly accordees = computed(() => new Set(this.selectedRole()?.permissions.map(p => p.publicId) ?? []));

  readonly totalAccordees = computed(() => this.attribuables().filter(p => this.accordees().has(p.publicId)).length);
  readonly tauxAccordees = computed(() => {
    const total = this.attribuables().length;
    return total ? Math.round((this.totalAccordees() / total) * 100) : 0;
  });

  /** Domaines affichés, filtrés par la recherche (description ou code). */
  readonly groupes = computed<PermissionGroup[]>(() => {
    const q = normaliser(this.recherche());
    const perms = q
      ? this.attribuables().filter(p => normaliser(`${p.description} ${p.name}`).includes(q))
      : this.attribuables();
    return grouperParDomaine(perms);
  });

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.error.set(null);
    this.roleService.getAll().subscribe({
      next: roles => {
        const metier = this.rolesMetier(roles);
        this.roles.set(metier);
        if (metier.length > 0) this.selectedRolePublicId.set(metier[0].publicId);
        this.loadPermissions();
      },
      error: () => {
        this.error.set('Impossible de charger les rôles. Vérifiez votre connexion.');
        this.loading.set(false);
      }
    });
  }

  private loadPermissions(): void {
    this.permissionService.getAll().subscribe({
      next: perms => {
        this.allPermissions.set(perms);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger les permissions.');
        this.loading.set(false);
      }
    });
  }

  /** ADMIN et AUDITOR ne se modifient pas ici (règles serveur : séparation des tâches). */
  private rolesMetier(roles: RoleDTO[]): RoleDTO[] {
    return roles.filter(r => r.name !== 'ADMIN' && r.name !== 'AUDITOR');
  }

  selectRole(publicId: string): void {
    this.selectedRolePublicId.set(publicId);
  }

  setRecherche(texte: string): void {
    this.recherche.set(texte);
  }

  isAccordee(permissionPublicId: string): boolean {
    return this.accordees().has(permissionPublicId);
  }

  nbAccordees(role: RoleDTO): number {
    const attribuables = new Set(this.attribuables().map(p => p.publicId));
    return role.permissions.filter(p => attribuables.has(p.publicId)).length;
  }

  nbAccordeesGroupe(group: PermissionGroup): number {
    return group.permissions.filter(p => this.isAccordee(p.publicId)).length;
  }

  togglePermission(perm: PermissionDTO): void {
    const role = this.selectedRole();
    if (!role || this.enCours().has(perm.publicId)) return;

    const retrait = this.isAccordee(perm.publicId);
    const appel$ = retrait
      ? this.roleService.removePermission(role.publicId, perm.publicId)
      : this.roleService.addPermission(role.publicId, perm.publicId);

    this.marquerEnCours(perm.publicId, true);
    appel$.subscribe({
      next: () => {
        this.rafraichirRoles(() => this.marquerEnCours(perm.publicId, false));
        this.toast.show(
          `« ${perm.description} » ${retrait ? 'retirée du' : 'accordée au'} rôle ${role.description}.`, 'success', 3000);
      },
      error: (err: HttpErrorResponse) => {
        this.marquerEnCours(perm.publicId, false);
        this.toast.show(err?.error?.message || 'La modification a échoué. Réessayez.', 'error');
      }
    });
  }

  private rafraichirRoles(fin: () => void): void {
    this.roleService.getAll().subscribe({
      next: roles => { this.roles.set(this.rolesMetier(roles)); fin(); },
      error: () => fin()
    });
  }

  private marquerEnCours(permissionPublicId: string, actif: boolean): void {
    this.enCours.update(s => {
      const copie = new Set(s);
      if (actif) copie.add(permissionPublicId); else copie.delete(permissionPublicId);
      return copie;
    });
  }
}
