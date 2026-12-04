/** Présentation des aménagements budgétaires, commune aux onglets de l'écran. */
import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';
import { TrimestreDTO } from '../../budget/services/trimestre.service';

export { formatAmount } from '../../shared/utils/amount';

export function typeLabel(type: string): string {
  return type === 'VIREMENT_CREDIT' ? 'Virement de crédits' : 'Réaffectation trimestrielle';
}

/** Trimestres d'une ligne déjà résolus (« T1, T2 »), « N/A » s'il n'y en a pas. */
export function trimestreLabel(ligne: LigneBudgetaireDTO): string {
  return ligne.trimestres?.length ? ligne.trimestres.map(t => t.libelle).join(', ') : 'N/A';
}

/** Trimestres désignés par leurs identifiants (« T1, T2 »), « — » s'ils sont inconnus. */
export function trimestreLabelFromIds(ids: string[] | undefined, trimestres: TrimestreDTO[]): string {
  if (!ids?.length) return '—';
  const labels = trimestres.filter(t => ids.includes(t.publicId!)).map(t => t.libelle);
  return labels.length ? labels.join(', ') : '—';
}
