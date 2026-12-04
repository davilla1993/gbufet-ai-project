export interface NomenclatureDTO {
  publicId?: string;
  code: string;
  libelle: string;
  niveau: number;
  parentPublicId?: string;
  versionPublicId?: string;
  active?: boolean;
  // Propriétés transientes pour l'affichage en arbre (UI uniquement)
  children?: NomenclatureDTO[];
  expanded?: boolean;
}
