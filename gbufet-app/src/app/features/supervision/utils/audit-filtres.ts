import { AuditFilters } from '../services/audit-log.service';

/** Valeurs du formulaire de filtres du journal. */
export interface AuditFormValue {
  dateDebut: string;
  dateFin: string;
  status: string;
  entityType: string;
  action: string;
  username: string;
}

/** Date locale (yyyy-MM-dd) en date-heure ISO attendue par le serveur ; début ou fin de journée. */
function toIso(d: string, endOfDay = false): string {
  if (!d) return '';
  return endOfDay ? `${d}T23:59:59` : `${d}T00:00:00`;
}

/** Paramètres de requête du journal à partir des filtres saisis. */
export function toAuditFilters(f: AuditFormValue, page: number, size: number): AuditFilters {
  return {
    page,
    size,
    dateDebut:  toIso(f.dateDebut),
    dateFin:    toIso(f.dateFin, true),
    status:     f.status,
    entityType: f.entityType,
    action:     f.action,
    username:   f.username,
  };
}
