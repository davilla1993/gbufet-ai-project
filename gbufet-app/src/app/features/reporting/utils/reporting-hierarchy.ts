import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';
import { LiquidationDTO } from '../../execution/models/liquidation.model';
import { HierarchyRow, Montants, ReportTotals } from '../models/reporting.model';

/** Montants d'une ligne : l'initial est figé à l'adoption ; avant, il se confond avec l'actuel. */
function montants(ligne: LigneBudgetaireDTO, exec: number): Montants {
  const previsionnel = ligne.montantPrevisionnel || 0;
  const initial = ligne.montantInitial ?? previsionnel;
  return { initial, amenagements: previsionnel - initial, previsionnel, execute: exec };
}

function sum(items: Montants[]): Montants {
  return items.reduce((t, m) => ({
    initial: t.initial + m.initial,
    amenagements: t.amenagements + m.amenagements,
    previsionnel: t.previsionnel + m.previsionnel,
    execute: t.execute + m.execute,
  }), { initial: 0, amenagements: 0, previsionnel: 0, execute: 0 });
}

function tauxOf(m: Montants): number {
  return m.previsionnel > 0 ? Math.round((m.execute / m.previsionnel) * 100) : 0;
}

function row(type: HierarchyRow['type'], code: string, libelle: string, m: Montants,
             detail: Pick<HierarchyRow, 'trimestre' | 'qte' | 'pu'> = { trimestre: '', qte: null, pu: null }): HierarchyRow {
  const disponible = m.previsionnel - m.execute;
  return { type, code, libelle, ...detail, ...m, disponible, taux: tauxOf(m) };
}

function trimestreLibelle(ligne: LigneBudgetaireDTO): string {
  return ligne.trimestres.map(t => t.libelle).join(', ');
}

/** Liquidé cumulé par ligne budgétaire. */
function executePerLigne(liquidations: LiquidationDTO[]): Map<string, number> {
  const execPerLigne = new Map<string, number>();
  liquidations.forEach(liq => {
    execPerLigne.set(liq.lignePublicId, (execPerLigne.get(liq.lignePublicId) || 0) + liq.montant);
  });
  return execPerLigne;
}

/** Hiérarchie article > paragraphe > compte > activité, sous-totaux compris. */
export function buildHierarchyRows(
  lignes: LigneBudgetaireDTO[], liquidations: LiquidationDTO[], libMap: Map<string, string>
): HierarchyRow[] {
  if (lignes.length === 0) return [];

  const execPerLigne = executePerLigne(liquidations);

  type LigneEntry = { ligne: LigneBudgetaireDTO; m: Montants };
  type CompteEntry = { libelle: string; lignes: LigneEntry[] };
  type ParaEntry = { libelle: string; comptes: Map<string, CompteEntry> };
  type ArtEntry = { libelle: string; paragraphes: Map<string, ParaEntry> };

  const articleMap = new Map<string, ArtEntry>();

  lignes.forEach(l => {
    const code = l.nomenclature.code;
    const artCode = code.substring(0, 2);
    const paraCode = code.length >= 3 ? code.substring(0, 3) : code;

    if (!articleMap.has(artCode)) {
      articleMap.set(artCode, { libelle: libMap.get(artCode) || artCode, paragraphes: new Map() });
    }
    const artEntry = articleMap.get(artCode)!;

    if (!artEntry.paragraphes.has(paraCode)) {
      artEntry.paragraphes.set(paraCode, { libelle: libMap.get(paraCode) || paraCode, comptes: new Map() });
    }
    const paraEntry = artEntry.paragraphes.get(paraCode)!;

    if (!paraEntry.comptes.has(code)) {
      paraEntry.comptes.set(code, { libelle: l.nomenclature.libelle, lignes: [] });
    }
    paraEntry.comptes.get(code)!.lignes.push({ ligne: l, m: montants(l, execPerLigne.get(l.publicId!) || 0) });
  });

  const rows: HierarchyRow[] = [];
  const byCode = <T>(entries: Map<string, T>) => Array.from(entries.entries()).sort((a, b) => a[0].localeCompare(b[0]));

  byCode(articleMap).forEach(([artCode, artData]) => {
    const artLignes = Array.from(artData.paragraphes.values())
      .flatMap(pd => Array.from(pd.comptes.values()).flatMap(cd => cd.lignes));
    rows.push(row('article', artCode, artData.libelle, sum(artLignes.map(e => e.m))));

    byCode(artData.paragraphes).forEach(([paraCode, paraData]) => {
      const paraLignes = Array.from(paraData.comptes.values()).flatMap(cd => cd.lignes);
      rows.push(row('paragraphe', paraCode, paraData.libelle, sum(paraLignes.map(e => e.m))));

      byCode(paraData.comptes).forEach(([compteCode, compteData]) => {
        rows.push(row('compte', compteCode, compteData.libelle, sum(compteData.lignes.map(e => e.m))));

        // Direction, puis activité, puis trimestre : les lignes d'une même activité se suivent dans l'ordre T1 → T4
        compteData.lignes
          .map(e => ({ ...e, trimestre: trimestreLibelle(e.ligne) }))
          .sort((a, b) => a.ligne.direction.code.localeCompare(b.ligne.direction.code)
            || a.ligne.nomActivite.localeCompare(b.ligne.nomActivite)
            || a.trimestre.localeCompare(b.trimestre))
          .forEach(({ ligne, m, trimestre }) => {
            rows.push(row('activite', ligne.direction.code, ligne.nomActivite, m,
              { trimestre, qte: ligne.quantite, pu: ligne.prixUnitaire }));
          });
      });
    });
  });

  return rows;
}

/** Totaux généraux de l'état. */
export function computeTotals(lignes: LigneBudgetaireDTO[], liquidations: LiquidationDTO[]): ReportTotals {
  const execPerLigne = executePerLigne(liquidations);
  const t = sum(lignes.map(l => montants(l, execPerLigne.get(l.publicId!) || 0)));
  return { ...t, dispo: t.previsionnel - t.execute, taux: tauxOf(t) };
}
