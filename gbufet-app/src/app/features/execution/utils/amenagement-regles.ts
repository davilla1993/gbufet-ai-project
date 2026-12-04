import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';

/**
 * Miroir des règles serveur (AmenagementRegles) : une « ligne » = même compte, même direction,
 * même activité. Virement de crédit entre lignes différentes ; réaffectation entre trimestres d'une même ligne.
 */
export function cleLigne(l: LigneBudgetaireDTO): string {
  return `${l.nomenclature?.publicId}__${l.direction?.publicId}__${normaliserActivite(l.nomActivite)}`;
}

export function memeLigne(a: LigneBudgetaireDTO, b: LigneBudgetaireDTO): boolean {
  return cleLigne(a) === cleLigne(b);
}

export function memesTrimestres(a: LigneBudgetaireDTO, b: LigneBudgetaireDTO): boolean {
  const ta = new Set(a.trimestrePublicIds ?? []);
  const tb = new Set(b.trimestrePublicIds ?? []);
  return ta.size === tb.size && [...ta].every(id => tb.has(id));
}

function normaliserActivite(nom?: string): string {
  return (nom ?? '').trim().replace(/\s+/g, ' ').toLowerCase();
}
