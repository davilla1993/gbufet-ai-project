import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LigneBudgetaireDTO } from '../../../models/ligne-budgetaire.model';
import { formatAmount, statutBadgeClass } from '../../../utils/budget-format';
import { StatutLibellePipe } from '../../../../shared/pipes/statut-libelle.pipe';
import { ModaleDirective } from '../../../../shared/components/modale/modale';

/** Fiche de lecture d'une ligne budgétaire (aucune action). */
@Component({
  selector: 'app-ligne-detail-modal',
  standalone: true,
  imports: [ModaleDirective, CommonModule, StatutLibellePipe],
  templateUrl: './ligne-detail-modal.html',
  styleUrl: './ligne-detail-modal.scss'
})
export class LigneDetailModalComponent {
  ligne = input.required<LigneBudgetaireDTO>();
  /** Bouton « Historique » (permission ligne:historique). */
  historiqueVisible = input(false);
  closed = output<void>();
  historique = output<void>();

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;
}
