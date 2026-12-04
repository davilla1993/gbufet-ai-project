import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { UsersEcranService } from '../../services/users-ecran.service';
import { UserDTO } from '../../models/user.model';
import { estCompteProtege } from './users-regles';
import { UserFormComponent } from './user-form/user-form';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';

/**
 * Écran Utilisateurs : liste filtrée et paginée, confirmations et réinitialisation du mot de passe.
 * L'état et les actions sont dans UsersEcranService ; la saisie dans UserFormComponent.
 */
@Component({
  selector: 'app-users',
  standalone: true,
  imports: [ChampInvalideDirective, ModaleDirective, DatePipe, ReactiveFormsModule, UserFormComponent],
  providers: [UsersEcranService],
  templateUrl: './users.html',
  styleUrl: './users.scss'
})
export class UsersComponent implements OnInit {
  readonly ecran = inject(UsersEcranService);

  readonly estProtege = estCompteProtege;

  /** Fenêtre de saisie : ouverte pour une création (formUser = null) ou la modification d'un compte. */
  formOpen = signal(false);
  formUser = signal<UserDTO | null>(null);

  ngOnInit(): void {
    this.ecran.init();
  }

  openForm(user?: UserDTO): void {
    this.formUser.set(user ?? null);
    this.formOpen.set(true);
  }

  closeForm(): void {
    this.formOpen.set(false);
  }
}
