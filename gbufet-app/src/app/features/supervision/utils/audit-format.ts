/** Valeurs de filtre et libellés d'affichage du journal d'audit. */

export const STATUTS = ['SUCCESS', 'FAILED'];

export const ENTITY_TYPES = [
  'LIQUIDATION', 'LIGNE_BUDGETAIRE', 'COMPTE_RESERVE', 'OPERATION_COMPTE',
  'EXERCICE', 'NOMENCLATURE', 'USER', 'DIRECTION', 'PRESTATAIRE',
  'SECURITE',
];

export const ACTIONS = [
  'CREATE', 'UPDATE', 'DELETE', 'VALIDATE', 'REJECT', 'SUBMIT', 'ADOPT',
  'ACCESS_DENIED', 'TRANSITION_DENIED', 'PROPRE_DOSSIER_DENIED',
  'PIECE_AJOUT', 'PIECE_RETRAIT',
];

export const PAGE_SIZES = [10, 20, 50, 100];

const ENTITY_LABELS: Record<string, string> = {
  LIQUIDATION:      'Liquidation',
  LIGNE_BUDGETAIRE: 'Ligne Budgétaire',
  COMPTE_RESERVE:   'Compte Fonds d\'Équipement',
  OPERATION_COMPTE: 'Opération Compte',
  EXERCICE:         'Exercice',
  NOMENCLATURE:     'Nomenclature',
  USER:             'Utilisateur',
  DIRECTION:        'Direction',
  PRESTATAIRE:      'Prestataire',
  SECURITE:         'Sécurité',
};

const ACTION_LABELS: Record<string, string> = {
  CREATE:   'Création',
  UPDATE:   'Modification',
  DELETE:   'Suppression',
  VALIDATE: 'Validation',
  REJECT:   'Rejet',
  SUBMIT:   'Soumission',
  ADOPT:    'Adoption',
  ACCESS_DENIED:     'Accès refusé',
  TRANSITION_DENIED: 'Transition refusée',
  PROPRE_DOSSIER_DENIED: 'Propre dossier refusé',
  PIECE_AJOUT:   'Pièce jointe',
  PIECE_RETRAIT: 'Pièce retirée',
};

export function entityLabel(et: string): string {
  return ENTITY_LABELS[et] ?? et;
}

export function actionLabel(a: string): string {
  return ACTION_LABELS[a] ?? a;
}

export function statusClass(status: string): string {
  return status === 'SUCCESS' ? 'badge-success' : 'badge-danger';
}

export function statusLabel(status: string): string {
  return status === 'SUCCESS' ? 'Succès' : 'Erreur';
}

/** Adresse IP lisible : l'adresse locale IPv6 développée devient « ::1 (poste local) ». */
export function fmtIp(ip: string | undefined | null): string {
  if (!ip) return '—';
  if (ip === '0:0:0:0:0:0:0:1' || ip === '::1') return '::1 (poste local)';
  if (ip === '127.0.0.1') return '127.0.0.1 (poste local)';
  return ip;
}

export function fmtDate(dt: string): string {
  if (!dt) return '—';
  return new Intl.DateTimeFormat('fr-FR', {
    day: '2-digit', month: '2-digit', year: 'numeric',
    hour: '2-digit', minute: '2-digit', second: '2-digit',
  }).format(new Date(dt));
}
