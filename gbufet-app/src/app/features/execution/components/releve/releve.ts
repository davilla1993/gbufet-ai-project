import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReleveEcranService } from '../../services/releve-ecran.service';
import { OperationCompteDTO } from '../../models/compte-reserve.model';
import { formatAmount } from '../../../shared/utils/amount';
import { OperationsTableComponent } from './operations-table/operations-table';
import { DepassementsPanelComponent } from './depassements-panel/depassements-panel';
import { OperationFormComponent } from './operation-form/operation-form';
import { ReleveActionsComponent } from './releve-actions/releve-actions';
import { RelevePrintComponent } from './releve-print/releve-print';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ActivatedRoute } from '@angular/router';

/**
 * Compte fonds d'équipement : assemble onglets, filtres, barre d'actions et tableau du relevé.
 * L'état et les actions du circuit (soumission au TGE, validation, rejet, suppression) sont dans
 * ReleveEcranService ; ce composant garde la vue active et les fenêtres modales.
 */
@Component({
  selector: 'app-releve',
  standalone: true,
  imports: [DatePipe, ModaleDirective, FormsModule, OperationsTableComponent, DepassementsPanelComponent, OperationFormComponent,
            ReleveActionsComponent, RelevePrintComponent],
  providers: [ReleveEcranService],
  templateUrl: './releve.html',
  styleUrl: './releve.scss'
})
export class ReleveComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);

  readonly ecran = inject(ReleveEcranService);

  // ── Vue active ────────────────────────────────────────────────────────────
  vue = signal<'list' | 'form'>('list');
  /** Brouillon en cours de modification ; null pour une nouvelle opération. */
  editingOperation = signal<OperationCompteDTO | null>(null);

  // ── Modales de la page (suppression, rejet, validation) ───────────────────
  showDeleteConfirm        = signal(false);
  deletingOperationId      = signal<string | null>(null);
  deletingOperationLibelle = signal<string>('');

  showRejectModal = signal(false);
  motifRejet      = '';
  motifError      = signal('');

  showSubmitConfirm = signal(false);
  /** Opération affichée dans la fenêtre de détail. */
  operationDetail = signal<OperationCompteDTO | null>(null);
  showValidateConfirm = signal(false);

  readonly formatAmount = formatAmount;

  ngOnInit() {
    // ?onglet=PENDING : lien « Traiter » du tableau de bord du TGE
    const onglet = this.route.snapshot.queryParamMap.get('onglet');
    this.ecran.init(onglet === 'PENDING' || onglet === 'REJECTED' || onglet === 'VALIDATED' ? onglet : undefined);
  }

  // ── Saisie (OperationFormComponent) ───────────────────────────────────────
  openForm(op?: OperationCompteDTO) {
    this.editingOperation.set(op ?? null);
    this.vue.set('form');
  }

  backToList() {
    this.vue.set('list');
    this.ecran.charger(0);
  }

  onOperationSaved(message: string) {
    this.ecran.notifierSucces(message);
    this.backToList();
  }

  // ── Validation ────────────────────────────────────────────────────────────
  submitSelected() { if (this.ecran.selectedIds().length > 0) this.showSubmitConfirm.set(true); }
  cancelSubmit() { if (!this.ecran.submitting()) this.showSubmitConfirm.set(false); }
  confirmSubmit() {
    this.ecran.soumettre(() => this.showSubmitConfirm.set(false));
  }

  validateSelected() {
    if (this.ecran.selectedIds().length === 0) return;
    this.showValidateConfirm.set(true);
  }

  cancelValidate() { this.showValidateConfirm.set(false); }

  confirmValidate() {
    this.ecran.valider(() => this.showValidateConfirm.set(false));
  }

  // ── Rejet (individuel + motif obligatoire) ────────────────────────────────
  rejectSelected() {
    if (this.ecran.selectedIds().length !== 1) return;
    this.motifRejet = '';
    this.motifError.set('');
    this.showRejectModal.set(true);
  }

  cancelReject() {
    this.showRejectModal.set(false);
    this.motifRejet = '';
    this.motifError.set('');
  }

  confirmReject() {
    if (!this.motifRejet || !this.motifRejet.trim()) {
      this.motifError.set('Le motif du rejet est obligatoire.');
      return;
    }
    this.ecran.rejeter(this.motifRejet.trim(), () => {
      this.showRejectModal.set(false);
      this.motifRejet = '';
    });
  }

  // ── Suppression (brouillon) ───────────────────────────────────────────────
  askDeleteOperation(op: OperationCompteDTO) {
    this.deletingOperationId.set(op.publicId || null);
    this.deletingOperationLibelle.set(op.libelle);
    this.showDeleteConfirm.set(true);
  }

  cancelDeleteConfirm() {
    this.showDeleteConfirm.set(false);
    this.deletingOperationId.set(null);
    this.deletingOperationLibelle.set('');
  }

  confirmDelete() {
    const id = this.deletingOperationId();
    if (id) this.ecran.supprimer(id, () => this.cancelDeleteConfirm());
  }

  imprimerReleve() {
    window.print();
  }
}
