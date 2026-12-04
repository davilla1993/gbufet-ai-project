import { Component, OnInit, inject, input, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { AuthService } from '../../../../auth/services/auth.service';
import { LiquidationService } from '../../../../execution/services/liquidation.service';
import { CompteReserveService } from '../../../../execution/services/compte-reserve.service';
import { CompteReserveDTO, OperationCompteDTO, estDepassementAutorise } from '../../../../execution/models/compte-reserve.model';
import { fmt } from '../../../utils/dashboard-format';

/** Tableau de bord du compte fonds d'équipement (CDCF, ACF, TGE) : solde et dernières opérations. */
@Component({
  selector: 'app-compte-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './compte-dashboard.html',
  styleUrl: './compte-dashboard.scss'
})
export class CompteDashboardComponent implements OnInit {
  private readonly compteService = inject(CompteReserveService);
  private readonly liquidationService = inject(LiquidationService);
  private readonly authService = inject(AuthService);

  exercicePublicId = input.required<string>();
  exerciceAnnee = input(0);
  exerciceLibelle = input('');

  loading = signal(true);
  compte = signal<CompteReserveDTO | null>(null);
  operations = signal<OperationCompteDTO[]>([]);
  /** Demandes de dépassement attendant la décision du TGE (alerte en tête du tableau de bord). */
  depassementsEnAttente = signal(0);

  readonly fmt = fmt;
  readonly fmtShort = fmt;
  readonly estDepassementAutorise = estDepassementAutorise;

  ngOnInit(): void {
    forkJoin({
      compte: this.compteService.getCompte(this.exercicePublicId()),
      operations: this.compteService.getHistorique(this.exercicePublicId(), 0, 5),
      depassements: this.authService.hasPermission('compte:overdraft')
        ? this.liquidationService.getDemandesDepassement(this.exercicePublicId())
        : of([]),
    }).subscribe({
      next: r => {
        this.compte.set(r.compte);
        this.operations.set(r.operations.content);
        this.depassementsEnAttente.set(r.depassements.length);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
