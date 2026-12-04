import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LiquidationDTO } from '../../../models/liquidation.model';
import { formatAmount, statutBadgeClass } from '../../../utils/liquidation-format';
import { StatutLibellePipe } from '../../../../shared/pipes/statut-libelle.pipe';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { PiecesLectureComponent } from '../pieces/pieces-lecture/pieces-lecture';

/** Fiche de lecture d'une liquidation (aucune action). */
@Component({
  selector: 'app-liquidation-detail-modal',
  standalone: true,
  imports: [ModaleDirective, CommonModule, StatutLibellePipe, PiecesLectureComponent],
  templateUrl: './liquidation-detail-modal.html',
  styleUrl: './liquidation-detail-modal.scss'
})
export class LiquidationDetailModalComponent {
  liquidation = input.required<LiquidationDTO>();
  closed = output<void>();

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;
}
