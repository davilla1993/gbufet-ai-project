import { AuditLogDTO } from '../models/audit-log.model';
import { AuditFormValue } from './audit-filtres';
import { actionLabel, entityLabel, statusLabel } from './audit-format';

/** Lignes à imprimer : le rapport complet s'il a été chargé, sinon la page courante. */
export function logsAImprimer(rapportComplet: AuditLogDTO[], pageCourante: AuditLogDTO[]): AuditLogDTO[] {
  return rapportComplet.length > 0 ? rapportComplet : pageCourante;
}

/** Date d'édition affichée en tête du rapport imprimé. */
export function dateEdition(): string {
  return new Intl.DateTimeFormat('fr-FR', {
    day: '2-digit', month: 'long', year: 'numeric',
  }).format(new Date());
}

/**
 * Étendue réellement imprimée, pour que le papier ne laisse pas croire à une édition complète :
 * « Rapport complet : N entrée(s) » ou « Entrées a à b sur N ».
 */
export function etendueImpression(
  nbRapportComplet: number, nbPageCourante: number, page: number, taillePage: number, total: number
): string {
  if (nbRapportComplet > 0) return `Rapport complet : ${nbRapportComplet} entrée(s)`;
  if (nbPageCourante === 0) return 'Aucune entrée';
  const debut = page * taillePage + 1;
  return `Entrées ${debut} à ${debut + nbPageCourante - 1} sur ${total}`;
}

const dateCourte = (iso: string) => iso.split('-').reverse().join('/');

/** Critères de recherche appliqués, imprimés sous le titre (« Aucun filtre » sinon). */
export function criteresImpression(f: AuditFormValue): string {
  const criteres: string[] = [];
  if (f.dateDebut && f.dateFin) criteres.push(`du ${dateCourte(f.dateDebut)} au ${dateCourte(f.dateFin)}`);
  else if (f.dateDebut) criteres.push(`à partir du ${dateCourte(f.dateDebut)}`);
  else if (f.dateFin) criteres.push(`jusqu'au ${dateCourte(f.dateFin)}`);
  if (f.status) criteres.push(`statut : ${statusLabel(f.status)}`);
  if (f.entityType) criteres.push(`entité : ${entityLabel(f.entityType)}`);
  if (f.action) criteres.push(`action : ${actionLabel(f.action)}`);
  if (f.username) criteres.push(`utilisateur : ${f.username}`);
  return criteres.length ? `Critères : ${criteres.join(' ; ')}` : 'Aucun filtre';
}
