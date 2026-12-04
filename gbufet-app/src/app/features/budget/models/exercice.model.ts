export enum ExerciceStatus {
  OUVERT = 'OUVERT',
  CLOS   = 'CLOS',
}

export interface ExerciceBudgetaireDTO {
  publicId?: string;
  annee: number;
  libelle: string;
  statut: ExerciceStatus;
  dateOuverture: string;
  dateCloture?: string;
  exerciceReferenceId?: string;
  createdAt?: string;
  updatedAt?: string;
  saisieOuverte?: boolean;
}
