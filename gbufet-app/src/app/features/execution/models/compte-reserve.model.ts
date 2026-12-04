export type TypeOperation = 'CREDIT' | 'DEBIT';

export interface CompteReserveDTO {
  publicId?: string;
  exercicePublicId: string;
  exerciceAnnee: number;
  exerciceLibelle: string;
  solde: number;
  totalCredits: number;
  totalDebits: number;
}

/** Débit de liquidation passé en dépassement du solde, sur autorisation du TGE (indicateur fixé par le serveur). */
export function estDepassementAutorise(op: OperationCompteDTO): boolean {
  return op.typeOperation === 'DEBIT' && !!op.depassementAutorise;
}

export interface OperationCompteDTO {
  publicId?: string;
  compteReservePublicId?: string;
  typeOperation: TypeOperation;
  montant: number;
  libelle: string;
  reference?: string;
  dateOperation: string;
  soldeAvant?: number;
  soldeApres?: number;
  statutCode?: string;
  depassementAutorise?: boolean;
  motifRejet?: string;
}
