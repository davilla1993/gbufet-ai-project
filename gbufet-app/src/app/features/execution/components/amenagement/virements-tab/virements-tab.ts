import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { LigneBudgetaireDTO } from '../../../../budget/models/ligne-budgetaire.model';
import { AmenagementBudgetaireDTO, trierAmenagementsParStatut } from '../../../models/amenagement.model';
import { AmenagementService } from '../../../services/amenagement.service';
import { memeLigne } from '../../../utils/amenagement-regles';
import { formatAmount } from '../../../utils/amenagement-format';
import { SearchSelectComponent } from '../../../../shared/components/search-select/search-select';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';

/**
 * Onglet « Virements de crédits » : demande de virement d'une ligne vers une autre ligne
 * (autre compte, autre direction ou autre activité), soumise à l'OD ; liste des demandes.
 */
@Component({
  selector: 'app-virements-tab',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, SearchSelectComponent],
  templateUrl: './virements-tab.html',
  styleUrl: './virements-tab.scss'
})
export class VirementsTabComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly amenagementService = inject(AmenagementService);

  exercicePublicId = input.required<string>();
  /** Lignes adoptées (D4A) de l'exercice, trimestres résolus. */
  lignes = input.required<LigneBudgetaireDTO[]>();
  succes = output<string>();
  erreur = output<string>();
  detail = output<AmenagementBudgetaireDTO>();

  readonly virementForm = this.fb.group({
    sourceId: ['', Validators.required],
    cibleId:  ['', Validators.required],
    montant:  [null as number | null, [Validators.required, Validators.min(1)]]
  });
  loadingVirement = signal(false);
  showVirementModal = signal(false);
  showVirementConfirm = signal(false);

  virements = signal<AmenagementBudgetaireDTO[]>([]);
  loadingVirements = signal(false);

  readonly ligneId = (l: LigneBudgetaireDTO) => l.publicId!;
  readonly ligneTexte = (l: LigneBudgetaireDTO) =>
    `${l.direction.code} ${l.nomenclature.code} ${l.nomenclature.libelle} ${l.nomActivite}`;

  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    this.loadVirements();
  }

  private readonly sourceId = toSignal(this.virementForm.controls.sourceId.valueChanges, { initialValue: '' });
  /** Les autres trimestres de la ligne source relèvent de la réaffectation, pas du virement. */
  readonly ciblesVirement = computed(() => {
    const source = this.lignes().find(l => l.publicId === this.sourceId());
    return source ? this.lignes().filter(l => !memeLigne(source, l)) : this.lignes();
  });

  get ligneSourceCourante(): LigneBudgetaireDTO | null {
    return this.lignes().find(l => l.publicId === this.virementForm.value.sourceId) || null;
  }

  get ligneCibleCourante(): LigneBudgetaireDTO | null {
    return this.lignes().find(l => l.publicId === this.virementForm.value.cibleId) || null;
  }

  get dispoSource(): number {
    const l = this.ligneSourceCourante;
    return l ? l.montantPrevisionnel - (l.montantExecute || 0) : 0;
  }

  get virementMemeLigne(): boolean {
    const source = this.ligneSourceCourante;
    const cible = this.ligneCibleCourante;
    return !!source && !!cible && memeLigne(source, cible);
  }

  get virementValide(): boolean {
    const montant = this.virementForm.value.montant ?? 0;
    return this.virementForm.valid && montant > 0 && montant <= this.dispoSource && !this.virementMemeLigne;
  }

  submitVirement() {
    if (!this.virementValide) return;
    this.showVirementModal.set(false);
    this.showVirementConfirm.set(true);
  }

  confirmVirement() {
    this.showVirementConfirm.set(false);
    this.loadingVirement.set(true);
    this.erreur.emit('');

    const data = this.virementForm.getRawValue();
    const dto: AmenagementBudgetaireDTO = {
      type: 'VIREMENT_CREDIT',
      sourcePublicId: data.sourceId!,
      ciblePublicId: data.cibleId!,
      montant: data.montant!,
      exercicePublicId: this.exercicePublicId()
    };

    this.amenagementService.creer(dto).subscribe({
      next: () => {
        this.loadingVirement.set(false);
        this.succes.emit('Votre demande de virement a été soumise à l\'OD pour validation.');
        this.virementForm.reset();
        this.loadVirements();
      },
      error: (err) => {
        this.loadingVirement.set(false);
        this.erreur.emit(err.error?.message || 'Erreur lors de la soumission.');
      }
    });
  }

  loadVirements() {
    this.loadingVirements.set(true);
    this.amenagementService.getAll(this.exercicePublicId(), 'VIREMENT_CREDIT').subscribe({
      next: (page) => { this.virements.set(trierAmenagementsParStatut(page.content)); this.loadingVirements.set(false); },
      error: () => this.loadingVirements.set(false)
    });
  }
}
