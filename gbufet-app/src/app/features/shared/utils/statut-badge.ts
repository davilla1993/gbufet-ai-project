/**
 * Couleur du badge d'un statut, la même pour un même sens dans tous les circuits :
 * brouillon (gris), en attente d'une décision (orange), validé à une étape intermédiaire (bleu),
 * adopté ou approuvé (vert), rejeté (rouge). Classes globales .badge-* de styles.scss.
 */
const BADGES: Record<string, string> = {
  // Élaboration budgétaire
  D0: 'badge-secondary', D1: 'badge-warning', D2: 'badge-warning',
  D3A: 'badge-info', D4A: 'badge-success', D3B: 'badge-danger', D4B: 'badge-danger',
  // Liquidations
  C1: 'badge-secondary', C2: 'badge-warning', C3A: 'badge-info', C4T: 'badge-warning',
  C4A: 'badge-success', C3B: 'badge-danger', C4B: 'badge-danger', C4R: 'badge-danger',
  // Compte Fonds d'Équipement
  FR1: 'badge-secondary', FR2: 'badge-warning', FR3A: 'badge-success', FR3B: 'badge-danger',
  // Aménagements
  EN_ATTENTE_OD: 'badge-warning', APPROUVE: 'badge-success', REJETE: 'badge-danger',
};

export function statutBadgeClass(code?: string | null): string {
  return BADGES[code ?? ''] ?? 'badge-secondary';
}
