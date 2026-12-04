import { NomenclatureDTO } from '../../models/nomenclature.model';
import { NomenclatureVersionDTO } from '../../models/nomenclature-version.model';

/** Règles pures de l'écran Nomenclature : arborescence, libellés de niveau, actions possibles sur une version. */

/** Niveaux de la hiérarchie : article > paragraphe > ligne. */
export const NIVEAU_ARTICLE = 1;
export const NIVEAU_PARAGRAPHE = 2;
export const NIVEAU_LIGNE = 3;

export function articles(items: NomenclatureDTO[]): NomenclatureDTO[] {
  return items.filter(i => i.niveau === NIVEAU_ARTICLE);
}

/** Éléments pouvant servir de parent : articles et paragraphes. */
export function parentsPossibles(items: NomenclatureDTO[]): NomenclatureDTO[] {
  return items.filter(i => i.niveau === NIVEAU_ARTICLE || i.niveau === NIVEAU_PARAGRAPHE);
}

export function enfantsDe(items: NomenclatureDTO[], parentPublicId: string): NomenclatureDTO[] {
  return items.filter(i => i.parentPublicId === parentPublicId);
}

export function titreFormulaire(modification: boolean, niveau: number): string {
  if (modification) return 'Modifier l\'élément';
  if (niveau === NIVEAU_LIGNE) return 'Nouvelle Ligne Budgétaire';
  if (niveau === NIVEAU_PARAGRAPHE) return 'Nouveau Paragraphe';
  return 'Nouvel Article';
}

export function exempleCode(niveau: number): string {
  if (niveau === NIVEAU_LIGNE) return 'Ex : 211111';
  if (niveau === NIVEAU_PARAGRAPHE) return 'Ex : 211';
  return 'Ex : 21';
}

export function versionActive(versions: NomenclatureVersionDTO[]): NomenclatureVersionDTO | undefined {
  return versions.find(v => v.statut === 'ACTIVE');
}

export function estActive(version: NomenclatureVersionDTO): boolean {
  return version.statut === 'ACTIVE';
}

export function codeCopie(source: NomenclatureVersionDTO): string {
  return source.code + '-COPY';
}

export function libelleCopie(source: NomenclatureVersionDTO): string {
  return 'Copie de ' + source.libelle;
}

export function confirmationActivation(version: NomenclatureVersionDTO): string {
  return `Voulez-vous vraiment activer la version "${version.libelle}" ? Cela archivera la version actuelle.`;
}
