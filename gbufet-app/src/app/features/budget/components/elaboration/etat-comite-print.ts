import { escapeHtml } from '../../../shared/utils/escape-html';
import { ENTETE_OFFICIELLE_CSS, enteteOfficielleHtml } from '../../../shared/utils/entete-officielle-print';
import { EtatComite, RangeeEtatComite } from './etat-comite-regles';

export interface EtatComitePrintContext {
  etat: EtatComite;
  exerciceLabel: string;
  today: string;
  origin: string;
}

const fmt = (v: number | null | undefined) => (v || 0).toLocaleString('fr-FR');

/** Mention en regard des totaux de ligne et de direction, pour lire le montant sans hésiter. */
const MENTIONS: Partial<Record<RangeeEtatComite['niveau'], string>> = {
  ligne: 'Total toutes directions',
  direction: 'Total direction',
};

function rangeeHtml(r: RangeeEtatComite): string {
  if (r.niveau === 'activite') {
    const justif = r.justification ? `<div class="justif">${escapeHtml(r.justification)}</div>` : '';
    return `<tr class="r-activite">
        <td></td>
        <td class="lib">${escapeHtml(r.libelle)}${justif}</td>
        <td class="center">${escapeHtml(r.trimestre) || '—'}</td>
        <td class="right mono">${r.quantite ?? ''}</td>
        <td class="right mono">${r.prixUnitaire !== null ? fmt(r.prixUnitaire) : ''}</td>
        <td class="right mono">${fmt(r.montant)}</td>
        <td></td>
      </tr>`;
  }
  const mention = MENTIONS[r.niveau] ? `<span class="mention">${MENTIONS[r.niveau]}</span>` : '';
  return `<tr class="r-${r.niveau}">
        <td class="mono">${escapeHtml(r.code)}</td>
        <td class="lib" colspan="4">${escapeHtml(r.libelle)}${mention}</td>
        <td class="right mono">${fmt(r.montant)}</td>
        <td></td>
      </tr>`;
}

/** Document HTML autonome de l'état pour le comité de direction, prêt à imprimer (A4 paysage). */
export function buildEtatComitePrintHtml(ctx: EtatComitePrintContext): string {
  const { etat } = ctx;
  const origin = escapeHtml(ctx.origin);
  const exLabel = escapeHtml(ctx.exerciceLabel);

  return `<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8">
  <base href="${origin}/">
  <title>Comité de direction - Lignes soumises pour étude - ${exLabel}</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { font-family: Arial, sans-serif; font-size: 9px; color: #1e293b; background: white; }
    @page {
      size: A4 landscape; margin: 12mm 14mm 14mm;
      @bottom-left { content: "Généré par SYGEFE - Usage interne"; font-size: 8px; color: #666; }
      @bottom-right { content: "Page " counter(page) " / " counter(pages); font-size: 8px; color: #666; }
    }
    ${ENTETE_OFFICIELLE_CSS}
    .title-block { text-align: center; margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px solid #cbd5e1; }
    .title { font-size: 12px; font-weight: 900; text-transform: uppercase; text-decoration: underline; letter-spacing: 0.06em; }
    .subtitle { font-size: 9px; font-weight: 700; margin-top: 3px; letter-spacing: 0.04em; }
    .ref { font-size: 8px; color: #475569; margin-top: 3px; }
    table { width: 100%; border-collapse: collapse; table-layout: fixed;
            -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    thead { display: table-header-group; }
    th { background: #1e3a5f; color: white; padding: 5px 4px; border: 1px solid #000;
         font-size: 7.5px; font-weight: 800; text-transform: uppercase; text-align: left; }
    td { padding: 4px; border: 1px solid #000; font-size: 8px; vertical-align: top; word-break: break-word; }
    tr { break-inside: avoid; page-break-inside: avoid; }
    .c-code { width: 52px; } .c-tri { width: 50px; } .c-qte { width: 40px; }
    .c-pu { width: 86px; } .c-amt { width: 100px; } .c-dec { width: 190px; }
    .mono { font-variant-numeric: tabular-nums; }
    .right { text-align: right; white-space: nowrap; }
    .center { text-align: center; }
    .mention { float: right; font-size: 7px; font-weight: 600; font-style: italic; text-transform: none; }

    /* Niveaux : du plus foncé (article) au blanc (activité) */
    .r-article td { background: #1e293b; color: white; font-weight: 900; text-transform: uppercase; }
    .r-article, .r-paragraphe, .r-ligne { break-after: avoid; page-break-after: avoid; }
    .r-paragraphe td { background: #e2e8f0; font-weight: 800; }
    .r-paragraphe .lib { padding-left: 12px; }
    .r-ligne td { background: #dbe7f3; font-weight: 800; color: #0a4275; }
    .r-ligne .lib { padding-left: 20px; }
    .r-direction td { background: #f8fafc; font-weight: 700; }
    .r-direction .lib { padding-left: 28px; }
    .r-activite .lib { padding-left: 40px; }
    .justif { font-size: 7px; color: #64748b; font-style: italic; margin-top: 2px; }
    tr.total td { border-top: 2px solid #000; font-weight: 900; background: #f1f5f9; }
  </style>
</head>
<body>
  ${enteteOfficielleHtml(ctx.origin, ctx.today)}
  <div class="title-block">
    <div class="title">Prévisions budgétaires soumises pour étude</div>
    <div class="subtitle">COMITÉ DE DIRECTION — EXERCICE ${exLabel} — TOUTES DIRECTIONS</div>
    <div class="ref">${etat.nbLignes} ligne(s) au statut « Soumis pour étude »</div>
  </div>
  <table>
    <thead>
      <tr>
        <th class="c-code">Code</th>
        <th>Désignation</th>
        <th class="c-tri center">Trim.</th>
        <th class="c-qte right">Qté</th>
        <th class="c-pu right">P.U. (FCFA)</th>
        <th class="c-amt right">Montant (FCFA)</th>
        <th class="c-dec">Décision / observations</th>
      </tr>
    </thead>
    <tbody>
      ${etat.rangees.map(rangeeHtml).join('')}
      <tr class="total">
        <td colspan="5" class="right">TOTAL GÉNÉRAL</td>
        <td class="right mono">${fmt(etat.total)}</td>
        <td></td>
      </tr>
    </tbody>
  </table>
</body>
</html>`;
}
