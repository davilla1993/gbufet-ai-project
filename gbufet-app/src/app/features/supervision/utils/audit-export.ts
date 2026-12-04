import { AuditLogDTO } from '../models/audit-log.model';
import { csvRow } from '../../shared/utils/csv';
import { actionLabel, entityLabel, fmtDate, statusLabel } from './audit-format';

const SEP = ';';
const HEADERS = ['Date/Heure', 'Utilisateur', 'Profil', 'Action', 'Entité', 'ID Entité', 'Détails', 'IP', 'Statut', 'Erreur'];

/** Contenu du fichier CSV du journal (BOM UTF-8 en tête, lignes séparées par CRLF). */
export function buildAuditCsv(rows: AuditLogDTO[]): string {
  const lines = [
    HEADERS.join(SEP),
    ...rows.map(r => csvRow([
      fmtDate(r.actionDate),
      r.username,
      r.profilActif,
      actionLabel(r.action),
      entityLabel(r.entityType),
      r.entityId,
      r.details,
      r.ipAddress,
      statusLabel(r.status),
      r.errorMessage,
    ], SEP)),
  ];
  return '﻿' + lines.join('\r\n');
}

export function auditCsvFilename(): string {
  return `journal-audit-${new Date().toISOString().slice(0, 10)}.csv`;
}
