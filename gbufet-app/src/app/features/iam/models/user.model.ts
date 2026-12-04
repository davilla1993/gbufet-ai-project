import { DirectionDTO } from './direction.model';

export interface PosteDTO {
  publicId?: string;
  code: string;
  name: string;
  active: boolean;
}

export interface PermissionDTO {
  publicId: string;
  name: string;
  description: string;
  /** Fixé par le serveur : « ADMIN » (rôle Administrateur seulement), « AUDIT » (non attribuable). */
  reservee?: 'ADMIN' | 'AUDIT' | null;
}

/** Permissions regroupées par domaine métier, pour l'écran d'affectation aux rôles. */
export interface PermissionGroup {
  /** Clé stable du domaine (suivi des listes). */
  name: string;
  libelle: string;
  icone: string;
  permissions: PermissionDTO[];
}

export interface RoleDTO {
  publicId: string;
  name: string;
  description: string;
  /** Un rôle désactivé ne donne aucune permission et ne s'attribue plus. */
  active?: boolean;
  permissions: PermissionDTO[];
}

export interface UserDTO {
  publicId: string;
  username: string;
  matricule: string;
  lastName: string;
  firstName: string;
  email: string;
  phoneNumber: string;
  poste: PosteDTO;
  active: boolean;
  /** Verrou temporaire après des mots de passe incorrects (distinct du blocage `active`). */
  locked: boolean;
  lockedUntil: string | null;
  direction: DirectionDTO;
  role: RoleDTO;
  additionalRoles?: RoleDTO[];
}

export interface UserCreateDTO {
  username: string;
  matricule: string;
  lastName: string;
  firstName: string;
  email: string;
  phoneNumber: string;
  postePublicId: string;
  directionPublicId: string;
  rolePublicId: string;
  additionalRolePublicIds?: string[];
}

export interface UserUpdateDTO {
  nom: string;
  prenom: string;
  phone_number?: string;
  poste_id: string;
  direction_id: string;
  role_id?: string;
  additional_role_ids?: string[];
}

/** Filtres de la liste des utilisateurs ; un champ vide est ignoré. */
export interface UserFilters {
  search?: string;
  rolePublicId?: string;
  directionPublicId?: string;
  etat?: '' | 'ACTIF' | 'DESACTIVE' | 'VERROUILLE';
}
