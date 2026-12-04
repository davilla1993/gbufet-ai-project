import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LiquidationEcranService } from '../../services/liquidation-ecran.service';
import { LiquidationDTO } from '../../models/liquidation.model';
import { formatAmount } from '../../utils/liquidation-format';
import { LiquidationActionsComponent } from './liquidation-actions/liquidation-actions';
import { LiquidationFiltresComponent } from './liquidation-filtres/liquidation-filtres';
import { LiquidationsTableComponent } from './liquidations-table/liquidations-table';
import { LiquidationSaisieComponent } from './liquidation-saisie/liquidation-saisie';
import { LiquidationEditModalComponent } from './liquidation-edit-modal/liquidation-edit-modal';
import { LiquidationDetailModalComponent } from './liquidation-detail-modal/liquidation-detail-modal';
import { ModaleDirective } from '../../../shared/components/modale/modale';

/**
 * Écran des liquidations : assemble les filtres, les onglets, la barre d'actions et le tableau.
 * L'état et les actions du circuit (soumission, validation, approbation, rejet, suppression) sont
 * dans LiquidationEcranService ; ce composant garde la vue active et les fenêtres modales.
 */
@Component({
  selector: 'app-liquidation',
  standalone: true,
  imports: [ModaleDirective, FormsModule, LiquidationActionsComponent, LiquidationFiltresComponent, LiquidationsTableComponent,
            LiquidationSaisieComponent, LiquidationEditModalComponent, LiquidationDetailModalComponent],
  providers: [LiquidationEcranService],
  templateUrl: './liquidation.html',
  styleUrl: './liquidation.scss'
})
export class LiquidationComponent implements OnInit {

  readonly ecran = inject(LiquidationEcranService);

  // ── Vue active (liste ou formulaire de saisie) ────────────────────────────
  vue = signal<'list' | 'form'>('list');

  // ── Modaux ────────────────────────────────────────────────────────────────
  showSubmitConfirm = signal(false);
  showValidateConfirm = signal(false);
  showRejectModal = signal(false);

  toDelete = signal<LiquidationDTO | null>(null);
  toEdit = signal<LiquidationDTO | null>(null);
  detailLigne = signal<LiquidationDTO | null>(null);
  motifRejet = '';
  motifError = signal('');

  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    this.ecran.init();
  }

  // ── Saisie (LiquidationSaisieComponent) ───────────────────────────────────
  openForm(): void {
    this.vue.set('form');
  }

  backToList(): void {
    this.vue.set('list');
    this.ecran.charger();
  }

  onSaisieSaved(): void {
    this.ecran.notifierSucces('Liquidation enregistrée avec succès (brouillon C1).');
    this.backToList();
  }

  // ── Soumission CDFM (C1 → C2) ─────────────────────────────────────────────
  openSubmitConfirm(): void { if (this.ecran.selectedCount() > 0) this.showSubmitConfirm.set(true); }
  cancelSubmit(): void { this.showSubmitConfirm.set(false); }

  confirmSubmit(): void {
    this.showSubmitConfirm.set(false);
    this.ecran.soumettre();
  }

  // ── Validation OD/OP ──────────────────────────────────────────────────────
  openValidateConfirm(): void { if (this.ecran.canValidate()) this.showValidateConfirm.set(true); }
  cancelValidate(): void { this.showValidateConfirm.set(false); }

  confirmValidate(): void {
    this.showValidateConfirm.set(false);
    this.ecran.valider();
  }

  // ── Rejet OD/OP (individuel + motif obligatoire) ──────────────────────────
  openRejectModal(): void {
    if (!this.ecran.canReject()) return;
    this.motifRejet = '';
    this.motifError.set('');
    this.showRejectModal.set(true);
  }
  cancelReject(): void { this.showRejectModal.set(false); }

  confirmReject(): void {
    if (!this.motifRejet.trim()) {
      this.motifError.set('Le motif du rejet est obligatoire.');
      return;
    }
    if (this.ecran.rejeter(this.motifRejet)) this.showRejectModal.set(false);
  }

  // ── Suppression (C1 uniquement) ───────────────────────────────────────────
  cancelDelete(): void { this.toDelete.set(null); }

  confirmDelete(): void {
    const l = this.toDelete();
    if (l) this.ecran.supprimer(l, () => this.toDelete.set(null));
  }

  // ── Modification (C1 uniquement) : LiquidationEditModalComponent ──────────
  onEditSaved(): void {
    this.toEdit.set(null);
    this.ecran.notifierSucces('Liquidation modifiée avec succès.');
    this.ecran.charger();
  }

  // ── Détail : LiquidationDetailModalComponent ──────────────────────────────
  openDetail(l: LiquidationDTO): void { this.detailLigne.set(l); }
  closeDetail(): void { this.detailLigne.set(null); }
}
