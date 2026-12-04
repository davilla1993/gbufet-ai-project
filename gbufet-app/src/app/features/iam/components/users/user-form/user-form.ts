import { Component, DestroyRef, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { UsersEcranService } from '../../../services/users-ecran.service';
import { PosteDTO, RoleDTO, UserCreateDTO, UserDTO, UserUpdateDTO } from '../../../models/user.model';
import { DirectionDTO } from '../../../models/direction.model';
import {
  INSTITUTIONAL_EMAIL_DOMAIN, emailInstitutionnel, institutionalEmailValidator
} from '../../../validators/institutional-email';
import { escapeHtml } from '../../../../shared/utils/escape-html';
import { SearchSelectComponent } from '../../../../shared/components/search-select/search-select';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import {
  basculerRoleAdditionnel, estRoleAdmin, rolesAdditionnelsProposes, rolesAttribuables, rolesDetenus
} from '../users-regles';

/**
 * Fenêtre de création / modification d'un utilisateur : formulaire, validateurs et rôles additionnels.
 * Créée à l'ouverture (user = null pour une création) et détruite à la fermeture.
 * L'enregistrement passe par UsersEcranService (fourni par la page).
 */
@Component({
  selector: 'app-user-form',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, ReactiveFormsModule, SearchSelectComponent],
  templateUrl: './user-form.html',
  styleUrl: './user-form.scss'
})
export class UserFormComponent implements OnInit {
  /** Compte à modifier ; null pour une création. */
  user = input<UserDTO | null>(null);
  roles = input.required<RoleDTO[]>();
  directions = input.required<DirectionDTO[]>();
  postes = input.required<PosteDTO[]>();

  fermer = output<void>();

  private readonly ecran = inject(UsersEcranService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);

  readonly emailDomain = INSTITUTIONAL_EMAIL_DOMAIN;
  readonly isEditing = computed(() => !!this.user());
  /** Compte de l'administrateur connecté : rôle, état et mot de passe non modifiables ici (règle serveur). */
  readonly editingOwnAccount = computed(() => { const u = this.user(); return !!u && this.ecran.estPropreCompte(u); });
  /** Erreur d'enregistrement affichée dans la fenêtre, jusqu'à nouvel essai ou fermeture (un toast passe trop vite). */
  readonly formError = signal<string | null>(null);

  /** IDs des rôles additionnels sélectionnés. */
  readonly additionalRoleIds = signal<Set<string>>(new Set());
  /** Rôle principal choisi dans le formulaire (signal, pour que les délégations proposées suivent). */
  private readonly primaryRoleId = signal('');
  /** Rôles déjà détenus par le compte en cours de modification : conservés dans les choix même désactivés. */
  private readonly heldRoleIds = signal<Set<string>>(new Set());

  readonly primaryIsAdmin = computed(() => estRoleAdmin(this.roles(), this.primaryRoleId()));
  readonly assignableRoles = computed(() => rolesAttribuables(this.roles(), this.heldRoleIds()));
  readonly availableAdditionalRoles = computed(() =>
    rolesAdditionnelsProposes(this.assignableRoles(), this.primaryRoleId(), this.primaryIsAdmin()));

  /** Directions et postes actifs, plus celui déjà affecté au compte modifié (même désactivé). */
  readonly directionsProposees = computed(() =>
    this.directions().filter(d => d.active !== false || d.publicId === this.user()?.direction.publicId));
  readonly postesProposes = computed(() =>
    this.postes().filter(p => p.active !== false || p.publicId === this.user()?.poste.publicId));
  readonly directionId    = (d: DirectionDTO) => d.publicId!;
  readonly directionLabel = (d: DirectionDTO) => `${d.code} - ${d.name}${d.active === false ? ' (désactivée)' : ''}`;
  readonly posteId    = (p: PosteDTO) => p.publicId!;
  readonly posteLabel = (p: PosteDTO) => `${p.name}${p.active === false ? ' (désactivé)' : ''}`;

  /** Envoi en cours : bouton désactivé, second envoi ignoré. */
  readonly saving = signal(false);

  readonly userForm = this.fb.group({
    publicId: [''],
    lastName: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
    firstName: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(20)]],
    matricule: ['', [Validators.required, Validators.maxLength(50)]],
    // Création : partie avant le @ seulement, le domaine est affiché à côté et ajouté à l'envoi.
    // Modification : adresse complète, en lecture seule.
    email: ['', [Validators.required, institutionalEmailValidator()]],
    phoneNumber: ['', [Validators.pattern(/^(?:\+228\s?)?\d{2}\s?\d{2}\s?\d{2}\s?\d{2}$/)]],
    directionPublicId: ['', Validators.required],
    postePublicId: ['', Validators.required],
    rolePublicId: ['', Validators.required]
  });

  constructor() {
    this.userForm.controls.rolePublicId.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(id => {
        this.primaryRoleId.set(id ?? '');
        if (estRoleAdmin(this.roles(), id)) this.additionalRoleIds.set(new Set());
      });
  }

  ngOnInit(): void {
    const user = this.user();
    this.userForm.reset();
    this.heldRoleIds.set(rolesDetenus(user));
    if (user) {
      this.userForm.patchValue({
        publicId: user.publicId,
        lastName: user.lastName,
        firstName: user.firstName,
        username: user.username,
        matricule: user.matricule,
        email: user.email,
        phoneNumber: user.phoneNumber,
        directionPublicId: user.direction.publicId,
        postePublicId: user.poste.publicId,
        rolePublicId: user.role.publicId
      });
      // Pré-cocher les rôles additionnels existants
      this.additionalRoleIds.set(new Set((user.additionalRoles || []).map(r => r.publicId)));
    }
    const roleControl = this.userForm.controls.rolePublicId;
    if (this.editingOwnAccount()) {
      roleControl.disable({ emitEvent: false });
    } else {
      roleControl.enable({ emitEvent: false });
    }
  }

  toggleAdditionalRole(rolePublicId: string): void {
    this.additionalRoleIds.update(s => basculerRoleAdditionnel(s, rolePublicId));
  }

  isAdditionalRoleSelected(rolePublicId: string): boolean {
    return this.additionalRoleIds().has(rolePublicId);
  }

  save(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }

    if (this.isEditing()) {
      const data = this.userForm.value;
      const name = escapeHtml(`${data.firstName} ${data.lastName}`);
      this.ecran.confirmer(
        'Confirmer la modification',
        `Vous êtes sur le point de modifier les informations de <strong>${name}</strong>. Cette action sera immédiatement appliquée.`,
        () => this.doSave());
      return;
    }

    this.doSave();
  }

  private doSave(): void {
    // Un seul envoi à la fois : un double clic (réseau lent) créerait deux fois le compte.
    if (this.saving()) return;
    this.saving.set(true);
    this.formError.set(null);
    const data = this.userForm.getRawValue() as Record<string, string>;
    const additionalIds = Array.from(this.additionalRoleIds());

    if (this.isEditing() && data['publicId']) {
      const updateData: UserUpdateDTO = {
        nom: data['lastName'],
        prenom: data['firstName'],
        phone_number: data['phoneNumber'],
        poste_id: data['postePublicId'],
        direction_id: data['directionPublicId'],
        role_id: data['rolePublicId'],
        additional_role_ids: additionalIds
      };
      this.ecran.modifier(data['publicId'], updateData).subscribe({
        next: () => { this.saving.set(false); this.fermer.emit(); },
        error: (err: HttpErrorResponse) => {
          this.saving.set(false);
          this.formError.set(err?.error?.message || 'Erreur lors de la mise à jour.');
        }
      });
    } else {
      const createData = {
        ...data, email: emailInstitutionnel(data['email']), additionalRolePublicIds: additionalIds
      } as unknown as UserCreateDTO;
      this.ecran.creer(createData).subscribe({
        next: () => { this.saving.set(false); this.fermer.emit(); },
        error: (err: HttpErrorResponse) => {
          this.saving.set(false);
          this.formError.set(err?.error?.message || 'Erreur lors de la création de l\'utilisateur.');
        }
      });
    }
  }
}
