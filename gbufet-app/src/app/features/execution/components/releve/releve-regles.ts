import { OperationCompteDTO } from '../../models/compte-reserve.model';

/** Onglets du relevé : en attente, rejetées, relevé validé. */
export type Tab = 'PENDING' | 'VALIDATED' | 'REJECTED';

/** Pouvoirs de l'utilisateur connecté sur le compte de réserve (issus de ses permissions). */
export interface DroitsCompte {
  canCreate: boolean;    // compte:write — saisie des opérations (CDCF)
  canSubmit: boolean;    // compte:submit — soumission au TGE
  canValidate: boolean;  // compte:validate — validation par le TGE
}

/** Statuts « en attente » vus par l'utilisateur : le TGE ne traite que les soumises (FR2). */
export function statutsEnAttente(d: DroitsCompte): string {
  return d.canValidate ? 'FR2' : 'FR1,FR2';
}

/** Statuts demandés au serveur pour un onglet. */
export function statutsOnglet(tab: Tab, d: DroitsCompte): string {
  if (tab === 'VALIDATED') return 'FR3A';
  if (tab === 'REJECTED') return 'FR3B';
  return statutsEnAttente(d);
}

/** Opération cochable : brouillon à soumettre (CDCF), ou soumise à valider (TGE). */
export function estSelectionnable(op: OperationCompteDTO, tab: Tab, d: DroitsCompte): boolean {
  return tab === 'PENDING'
    && ((d.canSubmit && op.statutCode === 'FR1') || (d.canValidate && op.statutCode === 'FR2'));
}

/** Brouillon (FR1) modifiable ou supprimable par l'agent de saisie. */
export function estModifiable(op: OperationCompteDTO, d: DroitsCompte): boolean {
  return d.canCreate && op.statutCode === 'FR1';
}

/** Colonne des cases à cocher : onglet « en attente », agent de saisie ou TGE. */
export function selectionActive(tab: Tab, d: DroitsCompte): boolean {
  return tab === 'PENDING' && (d.canSubmit || d.canValidate);
}

/** Totaux des opérations cochées, par sens : crédits et débits ne s'additionnent pas. */
export interface TotauxSelection { credits: number; debits: number; }

export function totauxSelection(operations: OperationCompteDTO[], ids: ReadonlySet<string>): TotauxSelection {
  const totaux: TotauxSelection = { credits: 0, debits: 0 };
  for (const op of operations) {
    if (!ids.has(op.publicId!)) continue;
    if (op.typeOperation === 'DEBIT') totaux.debits += op.montant;
    else totaux.credits += op.montant;
  }
  return totaux;
}

/** Opération à rejeter : le rejet est individuel, donc une seule opération cochée. */
export function operationARejeter(operations: OperationCompteDTO[], ids: readonly string[]): OperationCompteDTO | undefined {
  return ids.length === 1 ? operations.find(op => op.publicId === ids[0]) : undefined;
}
