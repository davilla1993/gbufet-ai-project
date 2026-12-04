import { Component, input, output } from '@angular/core';
import { formatAmount } from '../../../../shared/utils/amount';
import { TotauxSelection } from '../releve-regles';

/**
 * Barre d'actions sur la sélection : soumission au TGE (agent de saisie), validation et rejet (TGE).
 * La page l'affiche là où l'on peut cocher (onglet « en attente ») et traite les clics.
 * Styles : classes globales .action-bar (styles.scss), communes à l'élaboration et aux liquidations.
 */
@Component({
  selector: 'app-releve-actions',
  standalone: true,
  templateUrl: './releve-actions.html',
  styleUrl: './releve-actions.scss'
})
export class ReleveActionsComponent {
  selectedCount = input(0);
  totaux = input<TotauxSelection>({ credits: 0, debits: 0 });
  canSubmit = input(false);
  canValidate = input(false);

  submit = output<void>();
  validate = output<void>();
  reject = output<void>();

  readonly formatAmount = formatAmount;
}
