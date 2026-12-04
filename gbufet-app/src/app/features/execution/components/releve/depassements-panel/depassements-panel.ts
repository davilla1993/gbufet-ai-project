import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { LiquidationDTO } from '../../../models/liquidation.model';
import { LiquidationService } from '../../../services/liquidation.service';
import { formatAmount } from '../../../../shared/utils/amount';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { LiquidationDetailModalComponent } from '../../liquidation/liquidation-detail-modal/liquidation-detail-modal';

/**
 * Décisions du TGE sur les liquidations approuvées qui dépassent le solde du compte :
 * autoriser (le compte devient débiteur) ou refuser avec motif. Affiche aussi les refus passés.
 */
@Component({
  selector: 'app-depassements-panel',
  standalone: true,
  imports: [ModaleDirective, CommonModule, FormsModule, LiquidationDetailModalComponent],
  templateUrl: './depassements-panel.html',
  styleUrl: './depassements-panel.scss'
})
export class DepassementsPanelComponent implements OnInit {
  private readonly liquidationService = inject(LiquidationService);

  exercicePublicId = input.required<string>();
  /** « demandes » : décisions à prendre (onglet en attente) ; « refus » : historique (onglet rejetées). */
  vue = input<'demandes' | 'refus'>('demandes');
  /** Liquidation affichée en détail avant la décision. */
  detail = signal<LiquidationDTO | null>(null);
  /** Solde actuel du compte, pour montrer le solde après débit. */
  solde = input(0);
  succes = output<string>();
  erreur = output<string>();
  /** Une décision a été prise : la page recharge le relevé et le solde. */
  decided = output<void>();

  depassements           = signal<LiquidationDTO[]>([]);
  depassementsRefuses    = signal<LiquidationDTO[]>([]);
  depassementCible       = signal<LiquidationDTO | null>(null);
  depassementDecision    = signal<'AUTORISER' | 'REFUSER' | null>(null);
  depassementEnCours     = signal(false);
  depassementMotifError  = signal('');
  motifRefusDepassement  = '';

  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    if (this.vue() === 'demandes') {
      this.liquidationService.getDemandesDepassement(this.exercicePublicId()).subscribe({
        next: data => this.depassements.set(data),
        error: () => this.depassements.set([])
      });
    } else {
      this.liquidationService.getDepassementsRefuses(this.exercicePublicId()).subscribe({
        next: data => this.depassementsRefuses.set(data),
        error: () => this.depassementsRefuses.set([])
      });
    }
  }

  /** Solde du compte après le débit de la liquidation (négatif en cas de dépassement). */
  soldeApresDepassement(l: LiquidationDTO): number {
    return this.solde() - (l.montant || 0);
  }

  openDepassementDecision(l: LiquidationDTO, decision: 'AUTORISER' | 'REFUSER') {
    this.depassementCible.set(l);
    this.depassementDecision.set(decision);
    this.motifRefusDepassement = '';
    this.depassementMotifError.set('');
  }

  cancelDepassementDecision() {
    this.depassementCible.set(null);
    this.depassementDecision.set(null);
  }

  confirmDepassementDecision() {
    const l = this.depassementCible();
    const decision = this.depassementDecision();
    if (!l?.publicId || !decision) return;

    const motif = this.motifRefusDepassement.trim();
    if (decision === 'REFUSER' && !motif) {
      this.depassementMotifError.set('Le motif du refus est obligatoire.');
      return;
    }

    this.depassementEnCours.set(true);
    const appel = decision === 'AUTORISER'
      ? this.liquidationService.changerStatut(l.publicId, 'C4A')
      : this.liquidationService.changerStatut(l.publicId, 'C4R', motif);
    appel.subscribe({
      next: () => {
        this.depassementEnCours.set(false);
        this.cancelDepassementDecision();
        this.succes.emit(decision === 'AUTORISER'
          ? `Dépassement autorisé : la liquidation ${l.reference} est adoptée et le compte débité.`
          : `Dépassement refusé : la liquidation ${l.reference} est rejetée. Elle reste tracée dans les liquidations rejetées.`);
        this.load();
        this.decided.emit();
      },
      error: err => {
        this.depassementEnCours.set(false);
        this.cancelDepassementDecision();
        this.erreur.emit(err?.error?.message || 'Erreur lors du traitement de la demande de dépassement.');
      }
    });
  }
}
