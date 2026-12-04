import { CanDeactivateFn } from '@angular/router';

/** Écran qui peut contenir une saisie non enregistrée. */
export interface AvecSaisieNonEnregistree {
  saisieNonEnregistree(): boolean;
}

/**
 * Demande confirmation avant de quitter un écran dont la saisie n'est pas enregistrée
 * (menu latéral, bouton Précédent du navigateur, changement de profil…).
 */
export const saisieNonEnregistreeGuard: CanDeactivateFn<AvecSaisieNonEnregistree> = (ecran) =>
  !ecran?.saisieNonEnregistree() ||
  window.confirm('Des lignes saisies ne sont pas enregistrées. Quitter cette page et les perdre ?');
