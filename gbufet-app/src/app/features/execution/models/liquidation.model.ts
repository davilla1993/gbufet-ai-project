export type TypeLiquidation = 'PRESTATION_EXTERNE' | 'DEPENSE_INTERNE';

export interface LiquidationStatutDTO {
  code: string;
  libelle: string;
}

export interface LiquidationDTO {
  publicId?: string;
  reference?: string;

  // Circuit de validation (C1 → C4B)
  statutCode?: string;
  statutLibelle?: string;
  motifRejet?: string;

  lignePublicId: string;
  ligneCode?: string;
  ligneLibelle?: string;
  directionCode?: string;

  typeLiquidation: TypeLiquidation;
  montant: number;
  prestairePublicId?: string;
  prestaireNom?: string;
  beneficiaire?: string;
  /** Objet d'une prestation externe (150 caractères au plus), repris au relevé du compte de réserve. */
  objet?: string;
  numeroBonCommande?: string;
  numeroBonLivraison?: string;
  numeroFacture?: string;
  autrePiece?: string;
  trimestre: number;
  dateLiquidation: string;
  observation?: string;

  disponibleAvant?: number;
  disponibleApres?: number;
}
