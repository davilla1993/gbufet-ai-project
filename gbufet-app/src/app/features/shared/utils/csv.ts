/**
 * Cellule CSV sûre : neutralise l'injection de formule (valeur texte commençant par = + - @ tabulation ou \r,
 * préfixée d'une apostrophe) et met entre guillemets les valeurs contenant le séparateur, ", \n ou \r.
 * Un nombre reste un nombre : un montant négatif n'est pas une formule.
 */
export function csvCell(value: string | number | null | undefined, sep = ';'): string {
  if (value == null) return '';
  if (typeof value === 'number') return String(value);
  let s = /^[=+\-@\t\r]/.test(value) ? `'${value}` : value;
  s = s.replace(/"/g, '""');
  return s.includes(sep) || s.includes('"') || s.includes('\n') || s.includes('\r') ? `"${s}"` : s;
}

/** Assemble une ligne CSV à partir de valeurs brutes. */
export function csvRow(values: (string | number | null | undefined)[], sep = ';'): string {
  return values.map(v => csvCell(v, sep)).join(sep);
}
