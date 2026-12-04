import { csvRow } from '../../../shared/utils/csv';
import { LigneBudgetaireDTO } from '../../models/ligne-budgetaire.model';
import { Tab } from './elaboration-regles';

/**
 * Contenu CSV (sans BOM) des lignes affichées sur l'écran de saisie, filtres appliqués.
 * Le motif de rejet n'est exporté que pour l'onglet des instances rejetées.
 * `statutLibelle` : libellé du statut tel qu'affiché à l'écran pour le profil actif.
 */
export function buildElaborationCsv(
  lignes: LigneBudgetaireDTO[],
  tab: Tab,
  statutLibelle: (code: string, libelle: string) => string,
): string {
  const avecMotif = tab === 'REJECTED';
  const header = ['Code imputation', 'Libellé imputation', 'Activité', 'Direction', 'Trimestres',
    'Quantité', 'Prix unitaire', 'Montant', 'Statut', ...(avecMotif ? ['Motif de rejet'] : [])];
  const lines = lignes.map(l => csvRow([
    l.nomenclature.code,
    l.nomenclature.libelle,
    l.nomActivite,
    `${l.direction.code} – ${l.direction.name}`,
    (l.trimestres ?? []).map(t => t.libelle).join(', '),
    l.quantite ?? '',
    l.prixUnitaire ?? '',
    l.montantPrevisionnel ?? 0,
    statutLibelle(l.statut.code, l.statut.libelle),
    ...(avecMotif ? [l.motifRejet ?? ''] : []),
  ]));
  return [csvRow(header), ...lines].join('\n');
}

/** Nom du fichier exporté : prévisions, exercice et onglet (caractères sûrs pour un nom de fichier). */
export function elaborationCsvFilename(exerciceLabel: string, tab: Tab): string {
  const onglet: Record<Tab, string> = { PENDING: 'en_attente', VALIDATED: 'validees', REJECTED: 'rejetees' };
  const exercice = exerciceLabel.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/[^A-Za-z0-9]+/g, '_')
    .replace(/^_|_$/g, '');
  return `previsions_${exercice ? exercice + '_' : ''}${onglet[tab]}.csv`;
}
