import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CompteReserveDTO, OperationCompteDTO, estDepassementAutorise } from '../../../models/compte-reserve.model';
import { formatAmount } from '../../../../shared/utils/amount';
import { Tab } from '../releve-regles';

/** Relevé officiel imprimé (masqué à l'écran) : en-tête, synthèse du compte, opérations, signatures. */
@Component({
  selector: 'app-releve-print',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './releve-print.html',
  styleUrl: './releve-print.scss'
})
export class RelevePrintComponent {
  compte = input<CompteReserveDTO | null>(null);
  operations = input.required<OperationCompteDTO[]>();
  activeTab = input.required<Tab>();

  readonly formatAmount = formatAmount;
  readonly estDepassementAutorise = estDepassementAutorise;
  get today(): Date { return new Date(); }
}
