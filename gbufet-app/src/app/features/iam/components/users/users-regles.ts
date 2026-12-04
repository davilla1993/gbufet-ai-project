import { RoleDTO, UserDTO } from '../../models/user.model';

/** Règles pures de l'écran Utilisateurs (le serveur les rejoue toutes). */

/** Le rôle Administrateur ne se cumule avec aucun autre. */
export function estRoleAdmin(roles: RoleDTO[], rolePublicId: string | null | undefined): boolean {
  return roles.some(r => r.publicId === rolePublicId && r.name === 'ADMIN');
}

/** Rôles attribuables depuis l'écran : tous sauf Auditeur (géré dans la base) et sauf rôles désactivés (hors ceux déjà détenus). */
export function rolesAttribuables(roles: RoleDTO[], detenus: Set<string>): RoleDTO[] {
  return roles.filter(r => r.name !== 'AUDITOR' && (r.active !== false || detenus.has(r.publicId)));
}

/** Délégations possibles : rôles attribuables sauf le principal et Administrateur ; aucune si le principal est Administrateur. */
export function rolesAdditionnelsProposes(attribuables: RoleDTO[], principalId: string, principalAdmin: boolean): RoleDTO[] {
  if (principalAdmin) return [];
  return attribuables.filter(r => r.publicId !== principalId && r.name !== 'ADMIN');
}

/** Un seul rôle additionnel : cocher un rôle remplace le précédent, le décocher le retire. */
export function basculerRoleAdditionnel(selection: Set<string>, rolePublicId: string): Set<string> {
  return selection.has(rolePublicId) ? new Set() : new Set([rolePublicId]);
}

/** Compte auditeur : en lecture seule dans l'application (il contrôle l'administration). */
export function estCompteProtege(user: UserDTO): boolean {
  return user.role?.name === 'AUDITOR' || (user.additionalRoles ?? []).some(r => r.name === 'AUDITOR');
}

export function estPropreCompte(user: UserDTO, currentUserId: string | undefined): boolean {
  return user.publicId === currentUserId;
}

/** Rôles déjà détenus par un compte (principal et additionnels). */
export function rolesDetenus(user: UserDTO | null): Set<string> {
  return new Set(user ? [user.role.publicId, ...(user.additionalRoles || []).map(r => r.publicId)] : []);
}
