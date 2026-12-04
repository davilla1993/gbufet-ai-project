/** Présentation commune aux tableaux de bord. */

/** Montant avec séparateurs de milliers français (0 si absent). */
export function fmt(v: number | null | undefined): string {
  return new Intl.NumberFormat('fr-FR').format(v || 0);
}

/** Taux d'exécution (%) plafonné à 100. */
export function tauxExec(execute: number, previsionnel: number): number {
  return previsionnel > 0 ? Math.min(100, Math.round((execute / previsionnel) * 100)) : 0;
}

/** Vert au-delà de 70 %, orange au-delà de 30 %, rouge en dessous. */
export function tauxColor(taux: number): string {
  if (taux >= 70) return '#16a34a';
  if (taux >= 30) return '#f59e0b';
  return '#dc2626';
}

export function liqBadgeClass(code: string | undefined): string {
  switch (code) {
    case 'C1':  return 'liq-c1';
    case 'C2':  return 'liq-c2';
    case 'C3A': return 'liq-c3a';
    case 'C4A': return 'liq-c4a';
    case 'C3B': case 'C4B': case 'C4R': return 'liq-rej';
    default:    return 'liq-c1';
  }
}

/** Nom d'icône Material pour une action du journal. */
export function auditActionIcon(action: string): string {
  switch (action) {
    case 'CREATE': return 'add';
    case 'UPDATE': case 'UPDATE_ROLE': case 'UPDATE_STATUS': return 'edit';
    case 'DELETE': return 'delete';
    case 'LOGIN':  return 'login';
    case 'LOGOUT': return 'logout';
    case 'ACTIVATION': return 'check_circle';
    case 'DÉSACTIVATION': return 'lock';
    default: return 'description';
  }
}
