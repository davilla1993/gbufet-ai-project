import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { LigneBudgetaireDTO } from '../../../models/ligne-budgetaire.model';
import { LigneBudgetaireService } from '../../../services/ligne-budgetaire.service';
import { formatAmount, montantLigne } from '../../../utils/budget-format';
import { NomenclatureDTO } from '../../../models/nomenclature.model';
import { TrimestreDTO } from '../../../services/trimestre.service';
import { ImputationSelectComponent } from '../../imputation-select/imputation-select';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';

/**
 * Modification d'une ligne encore en saisie (D1) : imputation (article, paragraphe, ligne),
 * quantité, prix unitaire, objet, hors budget.
 * Deux temps : formulaire, puis confirmation du nouveau montant.
 */
@Component({
  selector: 'app-ligne-edit-modal',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, ImputationSelectComponent],
  templateUrl: './ligne-edit-modal.html',
  styleUrl: './ligne-edit-modal.scss'
})
export class LigneEditModalComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly ligneService = inject(LigneBudgetaireService);

  ligne = input.required<LigneBudgetaireDTO>();
  /** Correction d'une ligne rejetée : enregistre une nouvelle ligne (D1) au lieu de modifier celle-ci. */
  correction = input(false);
  /** Trimestres de l'exercice, proposés en correction (reprogrammation d'une activité). */
  trimestres = input<TrimestreDTO[]>([]);
  /** Ligne enregistrée : la page recharge la liste. */
  saved = output<void>();
  closed = output<void>();

  readonly form = this.fb.group({
    nomenclaturePublicId: ['', [Validators.required]],
    quantite:      [0, [Validators.min(0)]],
    prixUnitaire:  [0, [Validators.min(0)]],
    justification: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(500)]],
    isHorsBudget:  [false]
  });

  /** Nouvelle ligne de nomenclature choisie (null : imputation inchangée ou effacée). */
  nouvelleNom = signal<NomenclatureDTO | null>(null);
  saving = signal(false);
  error = signal('');
  showConfirm = signal(false);
  /** Trimestres retenus pour la correction (les trimestres clôturés ne peuvent pas être repris). */
  trimestresChoisis = signal<ReadonlySet<string>>(new Set());

  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    const l = this.ligne();
    this.form.patchValue({
      nomenclaturePublicId: l.nomenclature.publicId,
      quantite: l.quantite,
      prixUnitaire: l.prixUnitaire,
      justification: l.justification,
      isHorsBudget: l.isHorsBudget
    });
    const clotures = new Set(this.trimestres().filter(t => t.statut === 'CLOTURE').map(t => t.publicId));
    this.trimestresChoisis.set(new Set((l.trimestrePublicIds ?? []).filter(id => !clotures.has(id))));
  }

  basculerTrimestre(id: string): void {
    const s = new Set(this.trimestresChoisis());
    if (s.has(id)) s.delete(id); else s.add(id);
    this.trimestresChoisis.set(s);
  }

  /** Libellés des trimestres retenus, dans l'ordre (récapitulatif de la confirmation). */
  get libellesTrimestres(): string {
    return this.trimestres().filter(t => this.trimestresChoisis().has(t.publicId)).map(t => t.libelle).join(', ');
  }

  /** En correction, au moins un trimestre doit être retenu. */
  get trimestresInvalides(): boolean {
    return this.correction() && this.trimestresChoisis().size === 0;
  }

  /** Imputation affichée dans la confirmation : la nouvelle si elle a changé. */
  get imputation(): NomenclatureDTO {
    const n = this.nouvelleNom();
    return n && n.publicId === this.form.value.nomenclaturePublicId ? n : this.ligne().nomenclature;
  }

  get imputationModifiee(): boolean {
    return this.form.value.nomenclaturePublicId !== this.ligne().nomenclature.publicId;
  }

  get total(): number {
    return montantLigne(this.form.value.quantite, this.form.value.prixUnitaire);
  }

  requestSave(): void {
    if (this.form.invalid || this.trimestresInvalides) {
      this.form.markAllAsTouched();
      return;
    }
    this.showConfirm.set(true);
  }

  confirm(): void {
    const l = this.ligne();
    if (!l.publicId || this.form.invalid || this.trimestresInvalides) return;
    this.showConfirm.set(false);
    this.saving.set(true);

    const data = this.form.getRawValue();
    const payload: LigneBudgetaireDTO = {
      ...l,
      nomenclature:        { ...l.nomenclature, publicId: data.nomenclaturePublicId! },
      quantite:            data.quantite ?? 0,
      prixUnitaire:        data.prixUnitaire ?? 0,
      justification:       data.justification ?? '',
      isHorsBudget:        data.isHorsBudget ?? false,
      montantPrevisionnel: montantLigne(data.quantite, data.prixUnitaire),
      // L'objet saisi est aussi le nom de l'activité, comme à la création.
      nomActivite:         data.justification ?? '',
      // En correction, les trimestres choisis (reprogrammation) ; sinon ceux de la ligne
      trimestrePublicIds:  this.correction() ? [...this.trimestresChoisis()] : l.trimestrePublicIds
    };

    const requete = this.correction()
      ? this.ligneService.corrigerRejet(l.publicId, payload)
      : this.ligneService.update(l.publicId, payload);
    requete.subscribe({
      next: () => {
        this.saving.set(false);
        this.saved.emit();
      },
      error: err => {
        this.saving.set(false);
        this.error.set(err?.error?.message || err?.message || 'Une erreur système est survenue.');
      }
    });
  }
}
