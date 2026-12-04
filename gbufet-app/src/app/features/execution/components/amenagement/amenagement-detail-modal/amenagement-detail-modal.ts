import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AmenagementBudgetaireDTO } from '../../../models/amenagement.model';
import { ModaleDirective } from '../../../../shared/components/modale/modale';

/** Fiche de lecture d'une demande d'aménagement (aucune action). */
@Component({
  selector: 'app-amenagement-detail-modal',
  standalone: true,
  imports: [ModaleDirective, CommonModule],
  templateUrl: './amenagement-detail-modal.html',
  styleUrl: './amenagement-detail-modal.scss'
})
export class AmenagementDetailModalComponent {
  amenagement = input.required<AmenagementBudgetaireDTO>();
  closed = output<void>();
}
