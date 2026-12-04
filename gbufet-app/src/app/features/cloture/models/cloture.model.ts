import { ExerciceStatus } from '../../budget/models/exercice.model';
import { TrimestreStatut } from '../../budget/services/trimestre.service';

/** Dossiers encore en cours : tant qu'il en reste, ni visa ni clôture. */
export interface DossiersEnCoursDTO {
  lignes: number;
  liquidations: number;
  depassements: number;
  amenagements: number;
  operations: number;
}

export type NatureVisa = 'BUDGET' | 'COMPTE';

/** Visa posé. `retirable` : l'utilisateur connecté en est l'auteur et la cible n'est pas clôturée. */
export interface VisaClotureDTO {
  nature: NatureVisa;
  auteurNom: string;
  date: string;
  retirable: boolean;
}

/** `blocages` : raisons pour lesquelles la clôture serait refusée (vide : clôture possible). */
export interface EtatTrimestreDTO {
  publicId: string;
  libelle: string;
  statut: TrimestreStatut;
  dossiers: DossiersEnCoursDTO;
  visa: VisaClotureDTO | null;
  blocages: string[];
}

export interface EtatClotureDTO {
  exercicePublicId: string;
  annee: number;
  libelle: string;
  statut: ExerciceStatus;
  dossiers: DossiersEnCoursDTO;
  visaBudget: VisaClotureDTO | null;
  visaCompte: VisaClotureDTO | null;
  blocages: string[];
  trimestres: EtatTrimestreDTO[];
}

/** Lignes « 2 liquidations », « 1 aménagement »… pour les seuls nombres non nuls. */
export function decrireDossiers(d: DossiersEnCoursDTO): string[] {
  const ligne = (n: number, singulier: string, pluriel: string) => n > 0 ? [`${n} ${n > 1 ? pluriel : singulier}`] : [];
  return [
    ...ligne(d.lignes, 'ligne budgétaire', 'lignes budgétaires'),
    ...ligne(d.liquidations, 'liquidation', 'liquidations'),
    ...ligne(d.depassements, 'dépassement en attente du TGE', 'dépassements en attente du TGE'),
    ...ligne(d.amenagements, 'aménagement', 'aménagements'),
    ...ligne(d.operations, 'opération du compte', 'opérations du compte'),
  ];
}

/** Dossiers du périmètre « budget » (visa du CDFM). */
export function dossiersBudget(d: DossiersEnCoursDTO): number {
  return d.lignes + d.liquidations + d.depassements + d.amenagements;
}

/** Dossiers du périmètre « compte » (visa du TGE). */
export function dossiersCompte(d: DossiersEnCoursDTO): number {
  return d.operations + d.depassements;
}
