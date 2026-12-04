import { Component, input, output } from '@angular/core';
import { formatAmount } from '../../../utils/liquidation-format';
import { DroitsLiquidation } from '../liquidation-regles';

/**
 * Barres d'actions sur la sélection (onglet « en attente ») : soumission pour les créateurs,
 * validation / approbation et rejet pour les ordonnateurs. Les règles d'activation viennent de
 * la page ; le composant n'affiche que les boutons et relaie les clics.
 */
@Component({
  selector: 'app-liquidation-actions',
  standalone: true,
  templateUrl: './liquidation-actions.html',
  styleUrl: './liquidation-actions.scss'
})
export class LiquidationActionsComponent {
  droits = input.required<DroitsLiquidation>();
  selectedCount = input(0);
  totalMontant = input(0);
  /** Cible de la validation : C4A (approbation) ou C3A (validation). */
  nextValidCode = input('');
  canReject = input(false);
  canValidate = input(false);
  submitting = input(false);
  validating = input(false);
  rejecting = input(false);

  submit = output<void>();
  validate = output<void>();
  reject = output<void>();

  readonly formatAmount = formatAmount;
}
