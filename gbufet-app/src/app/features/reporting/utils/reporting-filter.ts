import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';
import { TrimestreDTO } from '../../budget/services/trimestre.service';
import { LiquidationDTO } from '../../execution/models/liquidation.model';
import { ReportingFilters } from '../models/reporting.model';

/** Codes de nomenclature retenus par les filtres article / paragraphe (préfixes). */
export interface NomenclatureFilterCodes {
  artCode?: string;
  paraCode?: string;
}

export function filterLignes(
  lignes: LigneBudgetaireDTO[], f: ReportingFilters, codes: NomenclatureFilterCodes, trimestres: TrimestreDTO[]
): LigneBudgetaireDTO[] {
  return lignes.filter(l => {
    if (f.directionId && l.direction.publicId !== f.directionId) return false;
    if (f.statutCode && l.statut.code !== f.statutCode) return false;
    if (f.trimestre) {
      const triIndex = Number(f.trimestre) - 1;
      const targetTriId = trimestres[triIndex]?.publicId;
      if (targetTriId && !l.trimestrePublicIds?.includes(targetTriId)) return false;
    }
    const code = l.nomenclature.code;
    if (f.ligneCode && code !== f.ligneCode) return false;
    if (codes.paraCode && !code.startsWith(codes.paraCode)) return false;
    if (codes.artCode && !code.startsWith(codes.artCode)) return false;
    return true;
  });
}

export function filterLiquidations(
  liquidations: LiquidationDTO[], lignes: LigneBudgetaireDTO[], f: ReportingFilters, codes: NomenclatureFilterCodes
): LiquidationDTO[] {
  return liquidations.filter(liq => {
    const ligne = lignes.find(l => l.publicId === liq.lignePublicId);
    if (!ligne) return false;
    if (f.directionId && ligne.direction.publicId !== f.directionId) return false;
    if (f.trimestre && liq.trimestre !== Number(f.trimestre)) return false;
    if (f.statutCode && ligne.statut.code !== f.statutCode) return false;
    const code = ligne.nomenclature.code;
    if (f.ligneCode && code !== f.ligneCode) return false;
    if (codes.paraCode && !code.startsWith(codes.paraCode)) return false;
    if (codes.artCode && !code.startsWith(codes.artCode)) return false;
    return true;
  });
}
