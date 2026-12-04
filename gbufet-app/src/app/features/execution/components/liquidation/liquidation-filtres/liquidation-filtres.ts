import { Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ExerciceBudgetaireDTO } from '../../../../budget/models/exercice.model';
import { DirectionDTO } from '../../../../iam/models/direction.model';

/**
 * Barre de filtres de l'écran des liquidations (exercice, direction, trimestre) et bouton de
 * nouvelle liquidation. Ne décide de rien : la page fournit les valeurs et reçoit les choix.
 */
@Component({
  selector: 'app-liquidation-filtres',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './liquidation-filtres.html',
  styleUrl: './liquidation-filtres.scss'
})
export class LiquidationFiltresComponent {
  exercices = input.required<ExerciceBudgetaireDTO[]>();
  exerciceId = input('');
  directions = input.required<DirectionDTO[]>();
  directionId = input('');
  trimestre = input('');
  /** Droit de saisie (liquidation:write) : affiche le bouton « Nouvelle liquidation ». */
  canCreate = input(false);

  exerciceChange = output<string>();
  directionChange = output<string>();
  trimestreChange = output<string>();
  nouvelleLiquidation = output<void>();
}
