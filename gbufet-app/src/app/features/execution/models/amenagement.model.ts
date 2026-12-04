import { LigneBudgetaireDTO } from '../../budget/models/ligne-budgetaire.model';

export type TypeAmenagement = 'VIREMENT_CREDIT' | 'VIREMENT_INTRA_LIGNE';
export type StatutAmenagement = 'EN_ATTENTE_OD' | 'APPROUVE' | 'REJETE';

export interface AmenagementBudgetaireDTO {
  publicId?: string;
  type: TypeAmenagement;
  statut?: StatutAmenagement;
  // Inputs (création)
  sourcePublicId?: string;
  ciblePublicId?: string;
  montant: number;
  nouvelleQuantiteSource?: number;
  nouvelleQuantiteCible?: number;
  motifRejet?: string;
  exercicePublicId?: string;
  // Outputs
  sourceLigne?: LigneBudgetaireDTO;
  cibleLigne?: LigneBudgetaireDTO;
  soumisParNom?: string;
  createdAt?: string;
}
/** Une « ligne » au sens métier (même compte, direction, activité) et ses lignes trimestrielles. */
export interface GroupeNomenclature {
  nomenclatureCode: string;
  nomenclatureLibelle: string;
  nomActivite: string;
  directionCode: string;
  directionPublicId: string;
  lignes: LigneBudgetaireDTO[];
  totalPrevisionnel: number;
}

/** Ordre d'affichage : en attente de l'OD (à traiter) en tête, puis approuvés, puis rejetés. */
const ORDRE_STATUTS_AMENAGEMENT: StatutAmenagement[] = ['EN_ATTENTE_OD', 'APPROUVE', 'REJETE'];

/** Demandes classées par statut (tri stable : à statut égal, l'ordre du serveur, plus récentes d'abord). */
export function trierAmenagementsParStatut(demandes: AmenagementBudgetaireDTO[]): AmenagementBudgetaireDTO[] {
  const rang = (s?: StatutAmenagement) => {
    const i = s ? ORDRE_STATUTS_AMENAGEMENT.indexOf(s) : -1;
    return i < 0 ? ORDRE_STATUTS_AMENAGEMENT.length : i;
  };
  return [...demandes].sort((a, b) => rang(a.statut) - rang(b.statut));
}
