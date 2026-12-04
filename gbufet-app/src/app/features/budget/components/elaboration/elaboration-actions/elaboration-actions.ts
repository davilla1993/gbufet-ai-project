import { Component, input, output } from '@angular/core';
import { DroitsElaboration } from '../elaboration-regles';
import { formatAmount } from '../../../utils/budget-format';

/**
 * Barres d'actions sur la sélection (onglet « en attente ») : soumission pour les agents et le CDFM,
 * validation / adoption et rejet pour les ordonnateurs. Les règles d'activation viennent de la page ;
 * le composant n'affiche que les boutons et relaie les clics.
 */
@Component({
  selector: 'app-elaboration-actions',
  standalone: true,
  templateUrl: './elaboration-actions.html',
  styleUrl: './elaboration-actions.scss'
})
export class ElaborationActionsComponent {
  droits = input.required<DroitsElaboration>();
  selectedCount = input(0);
  totalMontant = input(0);
  /** Cible de la soumission (D1 : étude, D2 : transmission à l'OD). */
  submitTargetCode = input('');
  /** Une ligne cochée a un montant nul : la transmission à l'OD est bloquée. */
  montantNulSelectionne = input(false);
  canReject = input(false);
  canValidateAction = input(false);
  submitting = input(false);
  validating = input(false);
  rejecting = input(false);

  submit = output<void>();
  validate = output<void>();
  reject = output<void>();

  readonly formatAmount = formatAmount;
}
