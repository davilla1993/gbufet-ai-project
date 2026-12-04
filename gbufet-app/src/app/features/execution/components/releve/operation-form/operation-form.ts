import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { OperationCompteDTO, TypeOperation } from '../../../models/compte-reserve.model';
import { CompteReserveService } from '../../../services/compte-reserve.service';
import { formatAmount } from '../../../../shared/utils/amount';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';

/** Saisie d'une opération du compte (brouillon FR1) ou modification d'un brouillon existant. */
@Component({
  selector: 'app-operation-form',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './operation-form.html',
  styleUrl: './operation-form.scss'
})
export class OperationFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly compteService = inject(CompteReserveService);

  exercicePublicId = input.required<string>();
  /** Brouillon à modifier ; absent pour une nouvelle opération. */
  operation = input<OperationCompteDTO | null>(null);
  /** Solde actuel du compte : un débit ne peut pas le dépasser ; null si le compte n'est pas chargé. */
  solde = input<number | null>(null);
  /** Opération enregistrée, avec le message de succès à afficher. */
  saved = output<string>();
  closed = output<void>();

  readonly operationForm = this.fb.group({
    typeOperation: ['CREDIT' as TypeOperation, [Validators.required]],
    montant:       [null as number | null, [Validators.required, Validators.min(1)]],
    libelle:       ['', [Validators.required, Validators.minLength(3)]],
    reference:     [''],
    dateOperation: [new Date().toISOString().split('T')[0], [Validators.required]]
  });
  saving = signal(false);
  showConfirm = signal(false);
  errorMessage = signal('');

  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    const op = this.operation();
    if (op) {
      this.operationForm.patchValue({
        typeOperation: op.typeOperation,
        montant: op.montant,
        libelle: op.libelle,
        reference: op.reference || '',
        dateOperation: op.dateOperation
      });
    }
  }

  get editing(): boolean { return !!this.operation()?.publicId; }

  /** Compte à découvert ou à zéro : un débit manuel dépasserait forcément le solde. */
  get debitImpossible(): boolean {
    const solde = this.solde();
    return solde !== null && solde <= 0;
  }

  get montantValide(): boolean {
    const montant = this.operationForm.value.montant;
    if (!montant || montant <= 0) return false;
    return this.operationForm.value.typeOperation !== 'DEBIT' || montant <= (this.solde() ?? 0);
  }

  openConfirm() {
    if (this.operationForm.invalid || !this.montantValide) {
      this.operationForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    this.showConfirm.set(true);
  }

  cancelConfirm() { this.showConfirm.set(false); }

  confirmSave() {
    if (this.operationForm.invalid) return;
    this.showConfirm.set(false);
    this.saving.set(true);

    const data = this.operationForm.getRawValue();
    const payload: OperationCompteDTO = {
      typeOperation: data.typeOperation!,
      montant:       data.montant!,
      libelle:       (data.libelle ?? '').trim(),
      reference:     data.reference?.trim() || undefined,
      dateOperation: data.dateOperation!
    };

    const id = this.operation()?.publicId;
    const request = id
      ? this.compteService.modifierOperation(id, payload)
      : this.compteService.creerOperation(this.exercicePublicId(), payload);

    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.saved.emit(id ? 'Opération modifiée avec succès.' : 'Opération enregistrée avec succès (brouillon FR1).');
      },
      error: err => {
        this.saving.set(false);
        this.errorMessage.set(err?.error?.message || 'Une erreur est survenue.');
      }
    });
  }
}
