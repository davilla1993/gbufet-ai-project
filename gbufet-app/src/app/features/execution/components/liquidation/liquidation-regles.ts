import { FormGroup, Validators } from '@angular/forms';
import { LiquidationDTO, TypeLiquidation } from '../../models/liquidation.model';
import { TrimestreDTO } from '../../../budget/services/trimestre.service';

/** Onglets de l'écran des liquidations. */
export type Tab = 'PENDING' | 'VALIDATED' | 'REJECTED';

/** Rejets définitifs : par l'OD (C3B), par l'approbateur (C4B), dépassement refusé par le TGE (C4R). */
export const STATUTS_REJETES = ['C3B', 'C4B', 'C4R'];

/** Pouvoirs de l'utilisateur connecté sur les liquidations (issus de ses permissions). */
export interface DroitsLiquidation {
  canCreate: boolean;    // liquidation:write
  canSubmit: boolean;    // liquidation:submit
  canValidate: boolean;  // liquidation:validate — ordonnateur délégué
  canApprove: boolean;   // liquidation:approve — ordonnateur principal
}

/**
 * Statuts d'un onglet, selon les pouvoirs de l'utilisateur. Envoyés au serveur : le filtre
 * s'applique à toutes les liquidations et non à la seule page affichée.
 */
export function statutsOnglet(tab: Tab, d: DroitsLiquidation): string[] {
  // Ordonnateurs : chacun ne voit en attente que ce qui lui est soumis (C2 pour l'OD, C3A pour l'OP)
  if (d.canValidate || d.canApprove) {
    if (tab === 'PENDING') return [...(d.canValidate ? ['C2'] : []), ...(d.canApprove ? ['C3A'] : [])];
    // C3A est « validée » pour l'OD, pas encore pour l'OP ; C4T : approuvée, en attente d'autorisation du TGE
    if (tab === 'VALIDATED') return d.canApprove ? ['C4T', 'C4A'] : ['C3A', 'C4T', 'C4A'];
    // L'OP ne voit que les rejets intervenus après lui : le sien (C4B) et celui du TGE (C4R), pas ceux de l'OD (C3B)
    if (d.canApprove && !d.canValidate) return ['C4B', 'C4R'];
    return STATUTS_REJETES;
  }

  // Créateurs / soumetteurs (directions, AFM, CDFM)
  if (d.canCreate || d.canSubmit) {
    if (tab === 'PENDING')   return ['C1', 'C2'];
    if (tab === 'VALIDATED') return ['C3A', 'C4T', 'C4A'];
    return STATUTS_REJETES;
  }
  return [];
}

/** Liquidation que l'utilisateur peut cocher pour la faire avancer (onglet « en attente »). */
export function estSelectionnable(l: LiquidationDTO, tab: Tab, d: DroitsLiquidation): boolean {
  if (tab !== 'PENDING') return false;
  const code = l.statutCode;
  return (d.canApprove && code === 'C3A')
    || (d.canValidate && code === 'C2')
    || (d.canCreate && !d.canValidate && code === 'C1');
}

/** Brouillon (C1) que l'utilisateur peut modifier ou supprimer. */
export function estModifiable(l: LiquidationDTO, d: DroitsLiquidation): boolean {
  return d.canCreate && l.statutCode === 'C1';
}

/** Colonne des cases à cocher : profils du circuit, onglet « en attente ». */
export function selectionActive(d: DroitsLiquidation, tab: Tab): boolean {
  return tab === 'PENDING' && (d.canCreate || d.canSubmit || d.canValidate || d.canApprove);
}

/** Validation (C2 → C3A) ou approbation (C3A → C4A) : une seule étape du circuit à la fois. */
export function peutValider(selection: LiquidationDTO[]): boolean {
  return new Set(selection.map(l => l.statutCode)).size === 1;
}

/** Cible de la validation selon le statut des lignes sélectionnées : C3A → C4A, C2 → C3A. */
export function cibleValidation(selection: LiquidationDTO[]): string {
  const toutesC3A = selection.length > 0 && selection.every(l => l.statutCode === 'C3A');
  return toutesC3A ? 'C4A' : 'C3A';
}

/** Cible du rejet : C3A → C4B, C2 → C3B. */
export function cibleRejet(selection: LiquidationDTO[]): string {
  return selection.some(l => l.statutCode === 'C3A') ? 'C4B' : 'C3B';
}

/** Total des montants des liquidations (montant absent compté pour zéro). */
export function totalMontants(liquidations: LiquidationDTO[]): number {
  return liquidations.reduce((s, l) => s + (l.montant || 0), 0);
}

/** Message de fin de validation ; `enAttenteTGE` : liquidations passées en C4T (dépassement du solde). */
export function messageValidation(count: number, cible: string, enAttenteTGE: number): string {
  const action = cible === 'C4A' ? 'approuvée(s)' : 'validée(s)';
  return enAttenteTGE === 0
    ? `${count} liquidation(s) ${action} avec succès.`
    : `${count} liquidation(s) ${action}, dont ${enAttenteTGE} en dépassement du solde du compte Fonds d'Équipement : `
      + `demande d'autorisation transmise au TGE.`;
}

/**
 * Numéro (1 à 4) du trimestre ouvert, ou null. Un seul trimestre est ouvert à la fois : c'est celui
 * de toute liquidation saisie ou modifiée, repris d'office par les formulaires.
 */
export function numeroTrimestreOuvert(trimestres: TrimestreDTO[]): number | null {
  const ouvert = trimestres.find(t => t.statut === 'OUVERT');
  const numero = Number(ouvert?.libelle.replace(/\D/g, ''));
  return numero >= 1 && numero <= 4 ? numero : null;
}

/** Longueur maximale de l'objet d'une prestation externe (comme le serveur). */
export const OBJET_MAX = 150;

/**
 * Prestation externe : prestataire et objet obligatoires ; dépense interne : bénéficiaire obligatoire.
 * Commun au formulaire de saisie et à la modale de modification.
 */
export function appliquerValidateursType(form: FormGroup, type: TypeLiquidation): void {
  const prestataire = form.get('prestairePublicId');
  const beneficiaire = form.get('beneficiaire');
  const objet = form.get('objet');
  if (type === 'PRESTATION_EXTERNE') {
    prestataire?.setValidators([Validators.required]);
    objet?.setValidators([Validators.required, Validators.minLength(3), Validators.maxLength(OBJET_MAX)]);
    beneficiaire?.clearValidators();
  } else {
    prestataire?.clearValidators();
    objet?.clearValidators();
    beneficiaire?.setValidators([Validators.required, Validators.minLength(3)]);
  }
  prestataire?.updateValueAndValidity();
  objet?.updateValueAndValidity();
  beneficiaire?.updateValueAndValidity();
}
