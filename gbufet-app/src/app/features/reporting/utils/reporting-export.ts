import { csvRow } from '../../shared/utils/csv';
import { HierarchyRow } from '../models/reporting.model';

/** Contenu CSV (sans BOM) de l'état d'exécution : en-tête, puis une ligne par ligne de la hiérarchie. */
export function buildReportingCsv(rows: HierarchyRow[]): string {
  const header = ['Type', 'Code', 'Désignation', 'Trimestre', 'Qté', 'P.U.', 'Initial', 'Aménagements',
    'Prévisionnel actuel', 'Liquidé', 'Disponible', 'Taux (%)'].join(';');
  const lines = rows.map(r => csvRow([
    r.type, r.code, r.libelle, r.trimestre,
    r.qte ?? '', r.pu ?? '',
    r.initial, r.amenagements, r.previsionnel, r.execute, r.disponible, r.taux
  ]));
  return [header, ...lines].join('\n');
}
