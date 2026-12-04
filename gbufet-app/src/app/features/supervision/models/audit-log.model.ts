export interface AuditLogDTO {
  publicId?: string;
  username?: string;
  userFullName?: string;
  /** Rôle principal du compte. */
  userRole?: string;
  /** Nom du rôle sous lequel l'action a été faite (profil actif). */
  profilActif?: string;
  action: string;
  entityType: string;
  entityId?: string;
  details?: string;
  ipAddress?: string;
  actionDate: string;
  status: 'SUCCESS' | 'FAILED';
  errorMessage?: string;
}

/** Synthèse du journal d'audit, calculée par le serveur sur tout le journal. */
export interface AuditStatsDTO {
  total: number;
  reussies: number;
  echecs: number;
  /** Du plus fréquent au moins fréquent. */
  parAction: { cle: string; nombre: number }[];
  parEntite: { cle: string; nombre: number }[];
}
