/** Montant en FCFA, séparateurs de milliers français (0 si absent). */
export function formatAmount(value: number | null | undefined): string {
  return (value || 0).toLocaleString('fr-FR');
}
