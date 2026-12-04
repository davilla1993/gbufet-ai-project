import { escapeHtml } from './escape-html';

/**
 * En-tête officiel des documents imprimés dans une fenêtre à part (ministère, armoiries, devise, date).
 * Styles et balisage vont ensemble : CSS dans le <style> du document, HTML en tête du <body>.
 */
export const ENTETE_OFFICIELLE_CSS = `
    .header { display: grid; grid-template-columns: 1fr 68px 1fr; align-items: center; gap: 12px; margin-bottom: 6px; }
    .header-left, .header-right { text-align: center; }
    .ministry, .country { font-size: 9px; font-weight: 900; text-transform: uppercase; line-height: 1.4; }
    .service, .motto { font-size: 7.5px; font-weight: 600; line-height: 1.4; }
    .motto { font-style: italic; }
    .date-now { font-size: 7.5px; font-style: italic; margin-top: 3px; }
    .hr { height: 1px; background: #000; width: 30px; margin: 3px auto; }
    .header-center { display: flex; flex-direction: column; align-items: center; }
    .logo { width: 54px; display: block; }
    .divider { border: none; border-top: 2px solid #1e293b; margin: 7px 0 10px; }`;

/** Balisage de l'en-tête ; `origin` sert à charger les armoiries, `today` est la date affichée. */
export function enteteOfficielleHtml(origin: string, today: string): string {
  return `<div class="header">
      <div class="header-left">
        <div class="ministry">MINISTÈRE DES FINANCES</div>
        <div class="ministry">ET DU BUDGET</div>
        <div class="hr"></div>
        <div class="service">SECRÉTARIAT GÉNÉRAL</div>
        <div class="hr"></div>
        <div class="service">DIRECTION GÉNÉRALE DU TRÉSOR</div>
        <div class="service">ET DE LA COMPTABILITÉ PUBLIQUE</div>
      </div>
      <div class="header-center">
        <img src="${escapeHtml(origin)}/logo.png" alt="Armoiries" class="logo">
      </div>
      <div class="header-right">
        <div class="country">RÉPUBLIQUE TOGOLAISE</div>
        <div class="hr"></div>
        <div class="motto">Travail — Liberté — Patrie</div>
        <div class="hr"></div>
        <div class="date-now">Lomé, le ${escapeHtml(today)}</div>
      </div>
    </div>
    <hr class="divider">`;
}
