export type NomenclatureVersionStatut = 'BROUILLON' | 'ACTIVE' | 'ARCHIVEE';

export interface NomenclatureVersionDTO {
  publicId?: string;
  code: string;
  libelle: string;
  statut: NomenclatureVersionStatut;
  nombreElements: number;
}
