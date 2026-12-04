import { Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ExerciceBudgetaireDTO } from '../../../models/exercice.model';
import { DirectionDTO } from '../../../../iam/models/direction.model';
import { TrimestreDTO } from '../../../services/trimestre.service';
import { DroitsElaboration, afficherFiltreDirection } from '../elaboration-regles';

/**
 * Barre de filtres de l'écran d'élaboration (exercice, direction, trimestre) et boutons de saisie
 * (fermer / ouvrir les saisies, nouvelle saisie). Ne décide de rien : la page fournit les valeurs
 * et les droits, et reçoit les choix.
 */
@Component({
  selector: 'app-elaboration-filtres',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './elaboration-filtres.html',
  styleUrl: './elaboration-filtres.scss'
})
export class ElaborationFiltresComponent {
  droits = input.required<DroitsElaboration>();
  exercices = input.required<ExerciceBudgetaireDTO[]>();
  exerciceId = input('');
  directions = input.required<DirectionDTO[]>();
  directionId = input('');
  trimestres = input.required<TrimestreDTO[]>();
  trimestreId = input('');
  saisieOuverte = input(true);
  saisieLoading = input(false);
  saisieBloquee = input(false);

  exerciceChange = output<string>();
  directionChange = output<string>();
  trimestreChange = output<string>();
  fermerSaisie = output<void>();
  ouvrirSaisie = output<void>();
  nouvelleSaisie = output<void>();

  readonly afficherFiltreDirection = afficherFiltreDirection;
}
