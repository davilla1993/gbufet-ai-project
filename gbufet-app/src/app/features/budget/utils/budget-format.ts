/** Présentation des données budgétaires, commune aux écrans du module budget. */

export { formatAmount } from '../../shared/utils/amount';

/** Classe CSS du badge d'un statut de ligne budgétaire : grille commune à tous les circuits. */
export { statutBadgeClass } from '../../shared/utils/statut-badge';

/** Mentions « [Report …] » d'une justification, affichées en étiquettes ; null s'il n'y en a pas. */
export function reportTags(text: string): string[] | null {
  return text.match(/\[Report[^\]]+\]/g);
}

/**
 * Montant d'une ligne = quantité × prix unitaire, arrondi au franc le plus proche :
 * même règle que le serveur (qui fait foi). L'arrondi intermédiaire à 6 décimales
 * absorbe l'imprécision du calcul flottant (2,3 × 100 = 229,99999…).
 */
export function montantLigne(quantite: number | null | undefined, prixUnitaire: number | null | undefined): number {
  return Math.round(Number(((quantite || 0) * (prixUnitaire || 0)).toFixed(6)));
}
