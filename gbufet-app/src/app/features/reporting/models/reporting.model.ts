/** Initial (à l'adoption) + aménagements (virements, réaffectations, reports) = prévisionnel actuel. */
export interface Montants {
  initial: number;
  amenagements: number;
  previsionnel: number;
  execute: number;
}

export interface HierarchyRow extends Montants {
  type: 'article' | 'paragraphe' | 'compte' | 'activite';
  code: string;
  libelle: string;
  trimestre: string;
  qte: number | null;
  pu: number | null;
  disponible: number;
  taux: number;
}

export interface ReportTotals extends Montants {
  dispo: number;
  taux: number;
}

/** Valeurs du formulaire de filtres de l'état d'exécution. */
export interface ReportingFilters {
  exerciceId?: string;
  directionId?: string;
  statutCode?: string;
  trimestre?: string;
  articleId?: string;
  paragrapheId?: string;
  ligneCode?: string;
}
