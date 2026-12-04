import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import { UserService } from '../../../../iam/services/user.service';
import { DirectionService } from '../../../../iam/services/direction.service';
import { PosteService } from '../../../../iam/services/poste.service';
import { RoleService } from '../../../../iam/services/role.service';
import { UserDTO, PosteDTO, RoleDTO } from '../../../../iam/models/user.model';
import { DirectionDTO } from '../../../../iam/models/direction.model';

/** Tableau de bord de l'administrateur : comptes, directions, postes et rôles. */
@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.scss'
})
export class AdminDashboardComponent implements OnInit {
  private readonly userService = inject(UserService);
  private readonly directionService = inject(DirectionService);
  private readonly posteService = inject(PosteService);
  private readonly roleService = inject(RoleService);

  loading = signal(true);
  adminDirections = signal<DirectionDTO[]>([]);
  adminPostes     = signal<PosteDTO[]>([]);
  adminRoles      = signal<RoleDTO[]>([]);

  // Compteurs : totaux calculés par le serveur sur tous les comptes (pas sur une page)
  adminUsersTotal   = signal(0);
  adminUsersActifs  = signal(0);
  adminUsersBlockes = signal(0);
  /** Derniers comptes créés (tri serveur sur la date de création). */
  adminRecentUsers  = signal<UserDTO[]>([]);
  adminRecentRoles  = computed(() => this.adminRoles().slice(0, 5));
  adminRecentPostes = computed(() => this.adminPostes().slice(0, 8));

  ngOnInit(): void {
    forkJoin({
      recents:    this.userService.getAll(0, 8, {}, 'createdAt,desc'),
      actifs:     this.userService.getAll(0, 1, { etat: 'ACTIF' }),
      desactives: this.userService.getAll(0, 1, { etat: 'DESACTIVE' }),
      directions: this.directionService.getAll(),
      postes:     this.posteService.getAll(),
      roles:      this.roleService.getAll(),
    }).subscribe({
      next: r => {
        this.adminRecentUsers.set(r.recents.content);
        this.adminUsersTotal.set(r.recents.page.totalElements);
        this.adminUsersActifs.set(r.actifs.page.totalElements);
        this.adminUsersBlockes.set(r.desactives.page.totalElements);
        this.adminDirections.set(r.directions);
        this.adminPostes.set(r.postes);
        this.adminRoles.set(r.roles);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
