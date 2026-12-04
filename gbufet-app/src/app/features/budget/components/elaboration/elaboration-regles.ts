import { LigneBudgetaireDTO } from '../../models/ligne-budgetaire.model';
import { DirectionDTO } from '../../../iam/models/direction.model';

/** Onglets de l'écran d'élaboration. */
export type Tab = 'PENDING' | 'VALIDATED' | 'REJECTED';

/** Pouvoirs de l'utilisateur connecté sur l'élaboration (issus de ses permissions). */
export interface DroitsElaboration {
  canSaisir: boolean;     // budget:create — agent de direction
  canSubmit: boolean;     // budget:submit — D0 → D1
  canTransmit: boolean;   // budget:transmit — D1 → D2 (transmission à l'OD)
  canReview: boolean;     // budget:review — modifier ou supprimer une ligne saisie (D1)
  canValidate: boolean;   // budget:validate — ordonnateur délégué
  canAdopt: boolean;      // budget:adopt — ordonnateur principal
  canSaisirHorsDelai: boolean; // saisie:hors-delai — saisir même quand les saisies sont fermées
  canToggleSaisie: boolean;    // saisie:controle — ouvrir / fermer les saisies (CDFM)
  canVoirTableauDeBordDirection: boolean; // dashboard:direction — consultation des directions
  canHistorique: boolean; // ligne:historique — consulter l'historique d'une ligne
  canCorrigerRejet: boolean; // budget:corriger-rejet — corriger une ligne rejetée
  isGlobalView: boolean;  // toutes directions (périmètre des données visibles)
  directionId?: string;   // direction de l'utilisateur
}

/** Ligne affichée dans l'onglet, selon les pouvoirs de l'utilisateur. */
export function visibleDansOnglet(l: LigneBudgetaireDTO, tab: Tab, d: DroitsElaboration): boolean {
  const code = l.statut.code;

  // Rejet corrigé : retiré des instances rejetées, la correction suit le circuit et l'historique trace tout
  if (tab === 'REJECTED' && l.correctionPublicId) return false;

  // Profils à vue globale (CDFM, OD, OP, administrateur, auditeur)
  if (d.isGlobalView || d.canValidate || d.canAdopt) {
    if (tab === 'PENDING') {
      // AFM, CDFM, auditeur… : supervision complète. D0 = brouillon privé de sa direction,
      // visible seulement des membres de cette direction (ex. AFM et CDFM pour la DAM).
      // D3A (visé par l'OD) relève de l'onglet « validées », comme pour les directions.
      if (d.isGlobalView && !d.canValidate && !d.canAdopt) {
        return ['D1', 'D2'].includes(code)
          || (code === 'D0' && l.direction.publicId === d.directionId);
      }
      // Chaque ordonnateur ne voit que ce qui lui est soumis : D2 pour l'OD, D3A pour l'OP
      return (d.canValidate && code === 'D2') || (d.canAdopt && code === 'D3A');
    }
    if (tab === 'VALIDATED') {
      // D3A est « validé » pour tous, sauf pour l'OP qui doit encore l'adopter
      return code === 'D4A' || (!d.canAdopt && code === 'D3A');
    }
    // L'OP ne voit que les rejets qui lui sont parvenus (D4B) ; les rejets de l'OD (D3B) ne passent pas par lui
    if (d.canAdopt && !d.canValidate) return code === 'D4B';
    return ['D3B', 'D4B'].includes(code);
  }

  // Directions : uniquement leurs propres lignes
  if (l.direction.publicId !== d.directionId) return false;
  if (tab === 'PENDING')   return ['D0', 'D1', 'D2'].includes(code);
  if (tab === 'VALIDATED') return ['D3A', 'D4A'].includes(code);
  return ['D3B', 'D4B'].includes(code);
}

/**
 * Ordre d'affichage : le circuit dans l'ordre (brouillon, soumis pour étude, soumis à l'OD,
 * visé par l'OD, adopté), puis les rejets (OD, OP). Ce qui attend une décision arrive en tête.
 */
const ORDRE_CIRCUIT = ['D0', 'D1', 'D2', 'D3A', 'D4A', 'D3B', 'D4B'];

/** Lignes classées par avancement dans le circuit (tri stable : l'ordre d'origine est gardé à statut égal). */
export function trierParStatut(lignes: LigneBudgetaireDTO[]): LigneBudgetaireDTO[] {
  const rang = (code: string) => { const i = ORDRE_CIRCUIT.indexOf(code); return i < 0 ? ORDRE_CIRCUIT.length : i; };
  return [...lignes].sort((a, b) => rang(a.statut.code) - rang(b.statut.code));
}

/** Ligne que l'utilisateur peut cocher pour la faire avancer dans le circuit (onglet « en attente »). */
export function estSelectionnable(l: LigneBudgetaireDTO, tab: Tab, d: DroitsElaboration): boolean {
  if (tab !== 'PENDING') return false;
  const code = l.statut.code;
  return (d.canAdopt && code === 'D3A')
    || (d.canValidate && code === 'D2')
    || (d.canTransmit && code === 'D1')
    || (d.canSubmit && code === 'D0');
}

/** Ligne encore en saisie que l'utilisateur peut modifier ou supprimer. */
export function estModifiable(l: LigneBudgetaireDTO, d: DroitsElaboration): boolean {
  const code = l.statut.code;
  return (d.canSaisir && code === 'D0') || (d.canReview && code === 'D1');
}

/** Ligne rejetée que l'utilisateur peut corriger : pas encore corrigée (une seule correction par rejet). */
export function estCorrigeable(l: LigneBudgetaireDTO, d: DroitsElaboration): boolean {
  return d.canCorrigerRejet && ['D3B', 'D4B'].includes(l.statut.code) && !l.correctionPublicId;
}

/** Au moins un profil du circuit (soumission, transmission, validation, adoption) : colonne et barres d'actions. */
export function participeAuCircuit(d: DroitsElaboration): boolean {
  return d.canSubmit || d.canTransmit || d.canValidate || d.canAdopt;
}

/** Onglets affichés : masqués pour les profils sans droits d'élaboration (consultation seule, ex. TGE). */
export function afficherOnglets(d: DroitsElaboration): boolean {
  return d.canSaisir || participeAuCircuit(d);
}

/** Colonne des cases à cocher : profils du circuit, onglet « en attente ». */
export function selectionActive(d: DroitsElaboration, tab: Tab): boolean {
  return participeAuCircuit(d) && tab === 'PENDING';
}

/** Filtre « direction » proposé : agents sans saisie, ou vue toutes directions. */
export function afficherFiltreDirection(d: DroitsElaboration): boolean {
  return !d.canSaisir || d.isGlobalView;
}

/**
 * Direction demandée au serveur pour charger les lignes. Le périmètre décide :
 * hors vue « toutes directions », l'utilisateur est cantonné à sa propre direction ;
 * en vue globale, il peut choisir une direction (filtre vide = toutes).
 */
export function directionDemandee(d: DroitsElaboration, filtreDirectionId: string): string | undefined {
  return d.isGlobalView ? (filtreDirectionId || undefined) : d.directionId;
}

/**
 * Notice « consultation seule » (TGE) : le profil voit les directions (tableau de bord direction)
 * mais n'a aucune action de soumission, validation ou adoption sur le budget.
 */
export function afficherNoticeTge(d: DroitsElaboration): boolean {
  return d.canVoirTableauDeBordDirection && !d.canSaisir && !d.canSubmit && !d.canValidate && !d.canAdopt;
}

/** Notice de l'agent qui saisit sans pouvoir soumettre : ses brouillons sont soumis par le directeur. */
export function afficherNoticeSoumissionDirecteur(d: DroitsElaboration): boolean {
  return d.canSaisir && !d.canSubmit && !d.canTransmit;
}

/** Les saisies sont fermées (par le CDFM) et l'utilisateur, qui saisit, n'a pas le droit de saisir hors délai. */
export function saisieBloquee(d: DroitsElaboration, saisieOuverte: boolean): boolean {
  return !saisieOuverte && d.canSaisir && !d.canSaisirHorsDelai;
}

/** Rejet : individuel, par un ordonnateur. */
export function peutRejeter(d: DroitsElaboration, nbSelectionnees: number): boolean {
  return nbSelectionnees === 1 && (d.canValidate || d.canAdopt);
}

/** Une seule étape du circuit à la fois : lignes cochées au même statut (D2 ou D3A). */
export function peutValider(d: DroitsElaboration, lignesCochees: LigneBudgetaireDTO[]): boolean {
  const statuts = new Set(lignesCochees.map(l => l.statut.code));
  return lignesCochees.length > 0 && statuts.size === 1 && (d.canValidate || d.canAdopt);
}

/** Cible de la soumission : brouillon (D0) → D1 (étude) ; saisie (D1) → D2 (OD). */
export function cibleSoumission(lignesCochees: LigneBudgetaireDTO[]): string {
  return lignesCochees.some(l => l.statut.code === 'D0') ? 'D1' : 'D2';
}

export function libelleConfirmationSoumission(cible: string, nbLignes: number): string {
  return cible === 'D1'
    ? `Soumettre ${nbLignes} brouillon(s) de la direction pour étude ?`
    : `Soumettre ${nbLignes} ligne(s) à l'Ordonnateur Délégué ?`;
}

/** Cible de la validation, selon le statut des lignes cochées : D3A → D4A (adoption), D2 → D3A (visa). */
export function cibleValidation(lignesCochees: LigneBudgetaireDTO[]): string {
  const toutesD3A = lignesCochees.length > 0 && lignesCochees.every(l => l.statut.code === 'D3A');
  return toutesD3A ? 'D4A' : 'D3A';
}

/** Cible du rejet : D3A → D4B, sinon D3B. */
export function cibleRejet(lignesCochees: LigneBudgetaireDTO[]): string {
  return lignesCochees.some(l => l.statut.code === 'D3A') ? 'D4B' : 'D3B';
}

/** Recherche (code, libellé, justification) et trimestre ; chaîne vide = pas de filtre. */
export function filtrerLignes(lignes: LigneBudgetaireDTO[], recherche: string, trimestreId: string): LigneBudgetaireDTO[] {
  let resultat = lignes;
  const q = recherche.toLowerCase();

  if (trimestreId) {
    resultat = resultat.filter(l => l.trimestrePublicIds?.includes(trimestreId));
  }

  if (q) {
    resultat = resultat.filter(l =>
      l.nomenclature?.code.toLowerCase().includes(q) ||
      l.nomenclature?.libelle.toLowerCase().includes(q) ||
      (l.justification && l.justification.toLowerCase().includes(q))
    );
  }
  return resultat;
}

export function totalPrevisionnel(lignes: LigneBudgetaireDTO[]): number {
  return lignes.reduce((s, l) => s + (l.montantPrevisionnel || 0), 0);
}

/** Une ligne au montant nul ou négatif bloque la transmission à l'OD. */
export function aMontantNul(lignes: LigneBudgetaireDTO[]): boolean {
  return lignes.some(l => (l.montantPrevisionnel || 0) <= 0);
}

/** Nombre de lignes par direction (« CODE – Nom »), pour la confirmation de soumission. */
export function repartitionParDirection(lignes: LigneBudgetaireDTO[]): { direction: string; count: number }[] {
  const map = new Map<string, number>();
  lignes.forEach(l => {
    const dir = l.direction.code + ' – ' + l.direction.name;
    map.set(dir, (map.get(dir) ?? 0) + 1);
  });
  return Array.from(map.entries()).map(([direction, count]) => ({ direction, count }));
}

export function libelleOnglet(tab: Tab): string {
  const labels: Record<Tab, string> = {
    PENDING: 'Instances en attente',
    VALIDATED: 'Instances validées',
    REJECTED: 'Instances rejetées'
  };
  return labels[tab] || '';
}

/** Direction affichée à l'impression : filtre choisi, sinon direction de l'utilisateur, sinon toutes. */
export function libelleDirectionImpression(
  directions: DirectionDTO[],
  filtreDirectionId: string,
  utilisateur: { directionPublicId?: string | null; directionCode?: string | null } | null | undefined,
  vueGlobale = false
): string {
  // Vue toutes directions sans filtre : le tableau imprimé couvre toutes les directions
  if (!filtreDirectionId && vueGlobale) return 'TOUTES DIRECTIONS CONFONDUES';
  const dirId = filtreDirectionId || utilisateur?.directionPublicId || '';
  const dir = dirId ? directions.find(d => d.publicId === dirId) : null;
  if (dir) return `${dir.code} – ${dir.name}`;
  return utilisateur?.directionCode ? `Direction ${utilisateur.directionCode}` : 'TOUTES DIRECTIONS CONFONDUES';
}
