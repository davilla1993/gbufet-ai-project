import { Pipe, PipeTransform, inject } from '@angular/core';
import { AuthService } from '../../auth/services/auth.service';

/** Statuts qui attendent la décision du profil actif, et la permission qui la lui donne. */
const A_APPROUVER: Record<string, string> = {
  D2:  'budget:validate',       // ligne soumise à l'OD
  D3A: 'budget:adopt',          // ligne visée par l'OD, à adopter par l'OP
  C2:  'liquidation:validate',  // liquidation soumise à l'OD
  C3A: 'liquidation:approve'    // liquidation validée par l'OD, à approuver par l'OP
};

export const LIBELLE_EN_ATTENTE = 'En attente d\'approbation';

/**
 * Libellé d'un statut vu par le profil actif : l'ordonnateur qui doit statuer lit
 * « En attente d'approbation » ; les autres profils gardent le libellé officiel.
 */
export function libelleStatutPourProfil(
  code: string | undefined, libelle: string | undefined, hasPermission: (p: string) => boolean
): string {
  const permission = code ? A_APPROUVER[code] : undefined;
  return permission && hasPermission(permission) ? LIBELLE_EN_ATTENTE : (libelle ?? '');
}

/** `{{ statut.libelle | statutLibelle: statut.code }}` */
@Pipe({ name: 'statutLibelle', standalone: true })
export class StatutLibellePipe implements PipeTransform {
  private readonly authService = inject(AuthService);

  transform(libelle: string | undefined, code: string | undefined): string {
    return libelleStatutPourProfil(code, libelle, p => this.authService.hasPermission(p));
  }
}
