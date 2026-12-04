/** Présentation des liquidations et des prestataires, commune aux écrans d'exécution. */
import { PrestaireDTO } from '../models/prestataire.model';

export { formatAmount } from '../../shared/utils/amount';

/** Classe CSS du badge d'un statut de liquidation : grille commune à tous les circuits. */
export { statutBadgeClass } from '../../shared/utils/statut-badge';

/** « Entreprise — Raison sociale » ou « Particulier — Prénom Nom ». */
export function prestataireLabel(p: PrestaireDTO | undefined): string {
  if (!p) return '';
  const type = p.typePrestataire === 'ENTREPRISE' ? 'Entreprise' : 'Particulier';
  const name = p.displayName || (p.typePrestataire === 'INDIVIDUEL'
    ? `${p.prenom || ''} ${p.nom || ''}`.trim()
    : p.denominationSociale || '');
  return `${type} — ${name}`;
}

/** Libellés courts des statuts, pour les panneaux étroits (historique de la ligne en saisie). */
const STATUT_LIBELLE_COURT: Record<string, string> = {
  C2:  'Soumis à l\'OD',
  C3A: 'Validé par l\'OD',
  C3B: 'Rejeté par l\'OD',
  C4B: 'Rejeté par l\'OP/OD',
  C4T: 'En attente du TGE',
  C4R: 'Rejeté par le TGE'
};

/** Libellé court du statut s'il en existe un, sinon le libellé officiel. */
export function statutLibelleCourt(code: string | undefined, libelle: string | undefined): string {
  return (code && STATUT_LIBELLE_COURT[code]) || libelle || '';
}
