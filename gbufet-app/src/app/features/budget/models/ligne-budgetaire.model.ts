import { NomenclatureDTO } from './nomenclature.model';
import { DirectionDTO } from '../../iam/models/direction.model';
import { TrimestreDTO } from '../services/trimestre.service';

export interface BudgetStatusDTO {
  publicId?: string;
  code: string;
  libelle: string;
}

export interface LigneBudgetaireDTO {
  publicId?: string;
  nomenclature: NomenclatureDTO;
  direction: DirectionDTO;
  exercicePublicId: string;
  
  nomActivite: string;
  isHorsBudget: boolean;

  quantite: number;
  prixUnitaire: number;
  montantPrevisionnel: number;
  montantExecute: number;
  /** Prévisionnel à l'adoption, figé ensuite ; absent avant adoption. */
  montantInitial?: number | null;
  justification: string;
  motifRejet?: string;

  trimestrePublicIds: string[];
  /** Trimestres de la ligne (libellé, statut), fournis par le serveur, triés T1 → T4. */
  trimestres: TrimestreDTO[];

  statut: BudgetStatusDTO;

  /** Ligne rejetée dont celle-ci est la correction (lecture seule). */
  ligneOriginePublicId?: string | null;
  /** Correction apportée à cette ligne rejetée, si elle a été corrigée (lecture seule). */
  correctionPublicId?: string | null;
}

/** Ligne envoyée à la création en lot (POST /lignes-budgetaires/bulk) : références par identifiant public. */
export interface LigneBudgetaireCreateDTO {
  nomenclature: { publicId?: string };
  direction: { publicId?: string };
  exercicePublicId: string;
  trimestrePublicIds: string[];
  quantite: number;
  prixUnitaire: number;
  montantPrevisionnel: number;
  justification?: string;
  nomActivite: string;
  isHorsBudget: boolean;
}

/** Entrée de l'historique d'une ligne (GET /lignes-budgetaires/{id}/historique) : valeurs après l'action. */
export interface LigneHistoriqueDTO {
  lignePublicId: string;
  date: string;
  auteurNom: string;
  auteurRole: string | null;
  auteurRoleLibelle: string | null;
  action: string;
  actionLibelle: string;
  statutAvant: string | null;
  statutApres: string;
  statutApresLibelle: string;
  nomActivite: string | null;
  imputationCode: string | null;
  quantite: number | null;
  prixUnitaire: number | null;
  montant: number | null;
  trimestres: string | null;
  justification: string | null;
  motif: string | null;
}
