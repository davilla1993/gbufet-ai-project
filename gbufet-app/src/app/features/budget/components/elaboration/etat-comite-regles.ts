import { LigneBudgetaireDTO } from '../../models/ligne-budgetaire.model';
import { NomenclatureDTO } from '../../models/nomenclature.model';

/** Statut des lignes présentées au comité de direction : « Soumis pour étude ». */
export const STATUT_SOUMIS_POUR_ETUDE = 'D1';

/** Niveaux de l'état, du plus haut au plus fin. */
export type NiveauEtatComite = 'article' | 'paragraphe' | 'ligne' | 'direction' | 'activite';

/** Rangée de l'état : un total (article, paragraphe, ligne, direction) ou une activité. */
export interface RangeeEtatComite {
  niveau: NiveauEtatComite;
  code: string;
  libelle: string;
  /** Activité seulement. */
  justification: string;
  trimestre: string;
  quantite: number | null;
  prixUnitaire: number | null;
  /** Total du groupe, ou montant de l'activité. */
  montant: number;
}

export interface EtatComite {
  rangees: RangeeEtatComite[];
  total: number;
  nbLignes: number;
}

const NIVEAUX_GROUPES: NiveauEtatComite[] = ['article', 'paragraphe', 'ligne', 'direction'];

interface Groupe {
  code: string;
  libelle: string;
  enfants: Map<string, Groupe>;
  lignes: LigneBudgetaireDTO[];
}

type Cle = { code: string; libelle: string };

const montant = (l: LigneBudgetaireDTO) => l.montantPrevisionnel || 0;
const trimestres = (l: LigneBudgetaireDTO) => l.trimestres?.map(t => t.libelle).join(', ') ?? '';

/**
 * Article et paragraphe d'une ligne, par la chaîne des parents de sa nomenclature ;
 * à défaut, par les préfixes du code (2 et 3 caractères), comme l'état d'exécution.
 */
function ancetres(l: LigneBudgetaireDTO, parId: Map<string, NomenclatureDTO>): [Cle, Cle] {
  const code = l.nomenclature.code;
  const noeud = l.nomenclature.publicId ? parId.get(l.nomenclature.publicId) : undefined;
  const paragraphe = noeud?.parentPublicId ? parId.get(noeud.parentPublicId) : undefined;
  const article = paragraphe?.parentPublicId ? parId.get(paragraphe.parentPublicId) : undefined;
  if (paragraphe && article) {
    return [{ code: article.code, libelle: article.libelle }, { code: paragraphe.code, libelle: paragraphe.libelle }];
  }
  const libelleDe = (c: string) => [...parId.values()].find(n => n.code === c)?.libelle ?? c;
  const codeArt = code.substring(0, 2);
  const codePara = code.substring(0, 3);
  return [{ code: codeArt, libelle: libelleDe(codeArt) }, { code: codePara, libelle: libelleDe(codePara) }];
}

function inserer(racine: Groupe, chemin: Cle[], ligne: LigneBudgetaireDTO): void {
  let courant = racine;
  for (const cle of chemin) {
    let enfant = courant.enfants.get(cle.code);
    if (!enfant) {
      enfant = { code: cle.code, libelle: cle.libelle, enfants: new Map(), lignes: [] };
      courant.enfants.set(cle.code, enfant);
    }
    courant = enfant;
  }
  courant.lignes.push(ligne);
}

function toutesLesLignes(g: Groupe): LigneBudgetaireDTO[] {
  return [...g.lignes, ...[...g.enfants.values()].flatMap(toutesLesLignes)];
}

function emettre(g: Groupe, profondeur: number, rangees: RangeeEtatComite[]): void {
  const enfants = [...g.enfants.values()].sort((a, b) => a.code.localeCompare(b.code));
  for (const enfant of enfants) {
    rangees.push({
      niveau: NIVEAUX_GROUPES[profondeur], code: enfant.code, libelle: enfant.libelle, justification: '',
      trimestre: '', quantite: null, prixUnitaire: null,
      montant: toutesLesLignes(enfant).reduce((s, l) => s + montant(l), 0),
    });
    emettre(enfant, profondeur + 1, rangees);
  }
  // Activités d'une direction : par nom, puis par trimestre (T1 → T4)
  [...g.lignes]
    .sort((a, b) => (a.nomActivite || '').localeCompare(b.nomActivite || '') || trimestres(a).localeCompare(trimestres(b)))
    .forEach(l => rangees.push({
      niveau: 'activite', code: '', libelle: l.nomActivite || l.nomenclature.libelle, justification: l.justification || '',
      trimestre: trimestres(l), quantite: l.quantite, prixUnitaire: l.prixUnitaire, montant: montant(l),
    }));
}

/**
 * État pour le comité de direction : lignes « Soumis pour étude » de toutes les directions,
 * Article › Paragraphe › Ligne (total toutes directions) › Direction (total de la direction) › activités.
 */
export function construireEtatComite(lignes: LigneBudgetaireDTO[], nomenclatures: NomenclatureDTO[]): EtatComite {
  const soumises = lignes.filter(l => l.statut.code === STATUT_SOUMIS_POUR_ETUDE);
  const parId = new Map(nomenclatures.filter(n => n.publicId).map(n => [n.publicId!, n]));
  const racine: Groupe = { code: '', libelle: '', enfants: new Map(), lignes: [] };

  soumises.forEach(l => {
    const [article, paragraphe] = ancetres(l, parId);
    inserer(racine, [
      article,
      paragraphe,
      { code: l.nomenclature.code, libelle: l.nomenclature.libelle },
      { code: l.direction.code, libelle: l.direction.name },
    ], l);
  });

  const rangees: RangeeEtatComite[] = [];
  emettre(racine, 0, rangees);
  return { rangees, total: soumises.reduce((s, l) => s + montant(l), 0), nbLignes: soumises.length };
}
