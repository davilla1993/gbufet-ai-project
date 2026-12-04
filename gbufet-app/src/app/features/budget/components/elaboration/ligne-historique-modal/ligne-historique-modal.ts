import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LigneBudgetaireDTO, LigneHistoriqueDTO } from '../../../models/ligne-budgetaire.model';
import { LigneBudgetaireService } from '../../../services/ligne-budgetaire.service';
import { statutBadgeClass } from '../../../utils/budget-format';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { construireHistorique } from './ligne-historique-regles';

/** Historique d'une ligne budgétaire : journal des actions (auteur, profil, valeurs, motifs). Lecture seule. */
@Component({
  selector: 'app-ligne-historique-modal',
  standalone: true,
  imports: [ModaleDirective, CommonModule],
  templateUrl: './ligne-historique-modal.html',
  styleUrl: './ligne-historique-modal.scss'
})
export class LigneHistoriqueModalComponent implements OnInit {
  private readonly ligneService = inject(LigneBudgetaireService);

  ligne = input.required<LigneBudgetaireDTO>();
  closed = output<void>();

  readonly chargement = signal(true);
  readonly erreur = signal(false);
  private readonly brut = signal<LigneHistoriqueDTO[]>([]);
  /** Plus récent en tête : ce qui vient de se passer se lit d'abord. */
  readonly entrees = computed(() => construireHistorique(this.brut()).reverse());

  readonly statutBadgeClass = statutBadgeClass;

  ngOnInit(): void {
    this.ligneService.getHistorique(this.ligne().publicId!).subscribe({
      next: h => { this.brut.set(h); this.chargement.set(false); },
      error: () => { this.erreur.set(true); this.chargement.set(false); }
    });
  }
}
