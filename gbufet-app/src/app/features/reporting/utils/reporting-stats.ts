import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';
import { NomenclatureDTO } from '../../budget/models/nomenclature.model';
import { LiquidationDTO } from '../../execution/models/liquidation.model';
import { ReportStats } from '../models/report-stats.model';

/** Prévu, liquidé, disponible et taux par nœud de nomenclature, remontés des lignes vers les articles. */
export function buildStatsByNomenclature(
  lignes: LigneBudgetaireDTO[], liquidations: LiquidationDTO[], nomenclatures: NomenclatureDTO[]
): Map<string, ReportStats> {
  const map = new Map<string, ReportStats>();

  // Initialisation
  nomenclatures.forEach(n => {
    map.set(n.publicId!, { prev: 0, exec: 0, liq: 0, disp: 0, taux: 0 });
  });

  // Agrégation des prévisions
  lignes.forEach(l => {
    const nomId = l.nomenclature.publicId;
    if (nomId && map.has(nomId)) {
      map.get(nomId)!.prev += (l.montantPrevisionnel || 0);
    }
  });

  // Agrégation des liquidations
  liquidations.forEach(liq => {
    const ligne = lignes.find(l => l.publicId === liq.lignePublicId);
    if (ligne && ligne.nomenclature.publicId) {
      const nomId = ligne.nomenclature.publicId;
      if (map.has(nomId)) {
        map.get(nomId)!.exec += liq.montant;
        map.get(nomId)!.liq += liq.montant;
      }
    }
  });

  // Remonter les montants des lignes vers les paragraphes, puis vers les articles
  [3, 2].forEach(niveau => {
    nomenclatures.filter(n => n.niveau === niveau).forEach(n => {
      if (n.parentPublicId && map.has(n.parentPublicId)) {
        const parentStats = map.get(n.parentPublicId)!;
        const myStats = map.get(n.publicId!)!;
        parentStats.prev += myStats.prev;
        parentStats.exec += myStats.exec;
        parentStats.liq += myStats.liq;
      }
    });
  });

  // Calcul des dispos et taux pour tous
  map.forEach(stats => {
    stats.disp = stats.prev - stats.exec;
    stats.taux = stats.prev > 0 ? Math.round((stats.exec / stats.prev) * 100) : 0;
  });

  return map;
}
