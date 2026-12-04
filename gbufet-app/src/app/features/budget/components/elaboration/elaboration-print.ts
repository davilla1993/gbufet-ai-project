import { LigneBudgetaireDTO } from '../../models/ligne-budgetaire.model';
import { escapeHtml } from '../../../shared/utils/escape-html';
import { ENTETE_OFFICIELLE_CSS, enteteOfficielleHtml } from '../../../shared/utils/entete-officielle-print';

/** Ce que le document imprimé affiche en en-tête, calculé par l'écran d'élaboration. */
export interface ElaborationPrintContext {
  lignes: LigneBudgetaireDTO[];
  exerciceLabel: string;
  directionLabel: string;
  tabLabel: string;
  today: string;
  origin: string;
  /** Libellé du statut tel qu'affiché à l'écran pour le profil actif. */
  statutLibelle: (code: string, libelle: string) => string;
}

const fmt = (v: number | null | undefined) => (v || 0).toLocaleString('fr-FR');

/** Document HTML autonome (styles compris) de la liste des lignes, prêt à imprimer. */
export function buildElaborationPrintHtml(ctx: ElaborationPrintContext): string {
  const { lignes } = ctx;
  const origin = escapeHtml(ctx.origin);
  const totalPrev = lignes.reduce((s, l) => s + (l.montantPrevisionnel || 0), 0);
  const totalExec = lignes.reduce((s, l) => s + (l.montantExecute || 0), 0);
  const totalDispo = totalPrev - totalExec;

  // Pagination laissée au navigateur : en-tête de tableau répété (thead), lignes jamais coupées,
  // numéro « Page x / y » dans la marge de la feuille (@page). Un découpage calculé à l'avance
  // ne correspondait pas aux pages réelles (feuilles presque vides, numérotation fausse).
  const rows = lignes.map(l => {
    const dispo = (l.montantPrevisionnel || 0) - (l.montantExecute || 0);
    const trimLabel = l.trimestres?.length ? l.trimestres.map(t => t.libelle).join(', ') : '—';
    const justif = l.justification ? `<div class="justif">${escapeHtml(l.justification)}</div>` : '';
    return `<tr>
        <td class="mono bold primary">${escapeHtml(l.nomenclature.code)}</td>
        <td><div class="bold">${escapeHtml(l.nomenclature.libelle)}</div>${justif}</td>
        <td class="center nowrap">${escapeHtml(l.direction.code)}</td>
        <td class="center">${escapeHtml(trimLabel)}</td>
        <td class="right mono">${fmt(l.montantPrevisionnel)}</td>
        <td class="right mono">${fmt(l.montantExecute)}</td>
        <td class="right mono${dispo < 0 ? ' neg' : ''}">${fmt(dispo)}</td>
        <td class="center">${escapeHtml(ctx.statutLibelle(l.statut.code, l.statut.libelle))}</td>
      </tr>`;
  }).join('');

  const exLabel = escapeHtml(ctx.exerciceLabel);
  const dirLabel = escapeHtml(ctx.directionLabel);
  const tabLabel = escapeHtml(ctx.tabLabel);

  return `<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8">
  <base href="${origin}/">
  <title>Prévisions Budgétaires - ${exLabel}</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { font-family: Arial, sans-serif; font-size: 9px; color: #1e293b; background: white; }
    @page {
      size: A4 landscape; margin: 12mm 14mm 14mm;
      @bottom-right { content: "Page " counter(page) " / " counter(pages); font-size: 8px; color: #666; }
    }
    ${ENTETE_OFFICIELLE_CSS}
    .title-block { text-align: center; margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px solid #cbd5e1; }
    .title { font-size: 12px; font-weight: 900; text-transform: uppercase; text-decoration: underline; letter-spacing: 0.06em; }
    .subtitle { font-size: 9px; font-weight: 700; margin-top: 3px; }
    table { width: 100%; border-collapse: collapse; table-layout: fixed; }
    thead { display: table-header-group; }
    th { background: #1e3a5f; color: white; padding: 5px 4px; border: 1px solid #000;
         font-size: 7.5px; font-weight: 800; text-transform: uppercase;
         -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    td { padding: 4px; border: 1px solid #cbd5e1; font-size: 8px; vertical-align: top; word-break: break-word; }
    .c-code { width: 56px; } .c-dir { width: 52px; } .c-tri { width: 46px; }
    td.right, td.nowrap { white-space: nowrap; }
    .c-amt  { width: 98px; } .c-stat { width: 58px; }
    .mono   { font-variant-numeric: tabular-nums; }
    .bold   { font-weight: 700; }
    .right  { text-align: right; }
    .center { text-align: center; }
    .neg    { color: #dc2626; }
    .primary { color: #0a4275; }
    .justif { font-size: 7px; color: #64748b; font-style: italic; margin-top: 2px; }
    tr.total td { border-top: 2px solid #000; font-weight: 900; background: #f1f5f9;
                  -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    tr { break-inside: avoid; page-break-inside: avoid; }
  </style>
</head>
<body>
  <div class="page-top">
    ${enteteOfficielleHtml(ctx.origin, ctx.today)}
    <div class="title-block">
      <div class="title">Etat d'exécution des dépenses</div>
      <div class="subtitle">EXERCICE ${exLabel} — ${dirLabel}</div>
      ${tabLabel ? `<div class="subtitle" style="margin-top:2px;font-size:8px;color:#475569;letter-spacing:0.05em;">${tabLabel.toUpperCase()}</div>` : ''}
    </div>
  </div>
  <table>
    <thead>
      <tr>
        <th class="c-code">Code</th>
        <th>Libellé / Objet</th>
        <th class="c-dir center">Dir.</th>
        <th class="c-tri center">Tri.</th>
        <th class="c-amt right">Prévisionnel (FCFA)</th>
        <th class="c-amt right">Exécuté (FCFA)</th>
        <th class="c-amt right">Disponible (FCFA)</th>
        <th class="c-stat center">Statut</th>
      </tr>
    </thead>
    <tbody>
      ${rows}
      <tr class="total">
        <td colspan="4" class="right bold">TOTAL GÉNÉRAL</td>
        <td class="right mono bold">${fmt(totalPrev)}</td>
        <td class="right mono bold">${fmt(totalExec)}</td>
        <td class="right mono bold">${fmt(totalDispo)}</td>
        <td></td>
      </tr>
    </tbody>
  </table>
</body>
</html>`;
}
