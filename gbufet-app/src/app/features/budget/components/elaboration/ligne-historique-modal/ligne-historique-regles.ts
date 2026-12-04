import { LigneHistoriqueDTO } from '../../../models/ligne-budgetaire.model';
import { formatAmount } from '../../../utils/budget-format';

/** Valeur d'une ligne telle qu'affichée dans l'historique. */
export interface ValeurHistorique {
  libelle: string;
  /** Valeur de l'entrée précédente ; absente à la première entrée ou si elle n'a pas changé. */
  avant?: string;
  valeur: string;
}

/** Entrée de l'historique prête à afficher : les valeurs complètes à la première, les seuls écarts ensuite. */
export interface EntreeHistorique {
  entree: LigneHistoriqueDTO;
  valeurs: ValeurHistorique[];
}

type Champ = { libelle: string; lire: (h: LigneHistoriqueDTO) => string };

const texte = (v: string | null | undefined) => (v ?? '').trim() || '—';
const nombre = (v: number | null | undefined) => v == null ? '—' : v.toLocaleString('fr-FR');

const CHAMPS: Champ[] = [
  { libelle: 'Imputation',     lire: h => texte(h.imputationCode) },
  { libelle: 'Activité',       lire: h => texte(h.nomActivite) },
  { libelle: 'Trimestres',     lire: h => texte(h.trimestres) },
  { libelle: 'Quantité',       lire: h => nombre(h.quantite) },
  { libelle: 'Prix unitaire',  lire: h => h.prixUnitaire == null ? '—' : formatAmount(h.prixUnitaire) },
  { libelle: 'Montant',        lire: h => formatAmount(h.montant ?? 0) },
  { libelle: 'Justification',  lire: h => texte(h.justification) },
];

/**
 * Historique en ordre chronologique → entrées à afficher. La première entrée montre toutes les valeurs ;
 * les suivantes ne montrent que ce qui a changé par rapport à l'entrée précédente (« avant → après »),
 * y compris d'une ligne rejetée à sa correction (montant rejeté → montant corrigé).
 */
export function construireHistorique(entrees: LigneHistoriqueDTO[]): EntreeHistorique[] {
  return entrees.map((entree, i) => {
    const precedente = i > 0 ? entrees[i - 1] : null;
    if (!precedente) {
      return { entree, valeurs: CHAMPS.map(c => ({ libelle: c.libelle, valeur: c.lire(entree) })) };
    }
    const valeurs = CHAMPS
      .map(c => ({ libelle: c.libelle, avant: c.lire(precedente), valeur: c.lire(entree) }))
      .filter(v => v.avant !== v.valeur);
    return { entree, valeurs };
  });
}
