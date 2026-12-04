import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { LigneBudgetaireDTO } from '../../../../budget/models/ligne-budgetaire.model';
import { TrimestreDTO } from '../../../../budget/services/trimestre.service';
import { AmenagementBudgetaireDTO, GroupeNomenclature, trierAmenagementsParStatut } from '../../../models/amenagement.model';
import { AmenagementService } from '../../../services/amenagement.service';
import { cleLigne, memesTrimestres } from '../../../utils/amenagement-regles';
import { formatAmount, trimestreLabel, trimestreLabelFromIds } from '../../../utils/amenagement-format';
import { SearchSelectComponent } from '../../../../shared/components/search-select/search-select';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';

/**
 * Onglet « Réaffectation trimestrielle » : déplacer du crédit entre deux trimestres d'une même ligne,
 * soumis à l'OD ; liste des demandes.
 */
@Component({
  selector: 'app-reaffectations-tab',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, SearchSelectComponent],
  templateUrl: './reaffectations-tab.html',
  styleUrl: './reaffectations-tab.scss'
})
export class ReaffectationsTabComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly amenagementService = inject(AmenagementService);

  exercicePublicId = input.required<string>();
  /** Lignes adoptées (D4A) de l'exercice, trimestres résolus. */
  lignes = input.required<LigneBudgetaireDTO[]>();
  trimestres = input.required<TrimestreDTO[]>();
  succes = output<string>();
  erreur = output<string>();
  detail = output<AmenagementBudgetaireDTO>();

  readonly intraForm = this.fb.group({
    montant:                [null as number | null, [Validators.required, Validators.min(1)]],
    nouvelleQuantiteSource: [null as number | null],
    nouvelleQuantiteCible:  [null as number | null]
  });
  loadingIntra = signal(false);
  showIntraModal = signal(false);
  showIntraConfirm = signal(false);

  readonly groupeCtrl = new FormControl('', { nonNullable: true });
  selectedGroupe = signal<GroupeNomenclature | null>(null);
  intraSourceId = signal('');
  intraCibleId = signal('');

  reaffectations = signal<AmenagementBudgetaireDTO[]>([]);
  loadingReaffectations = signal(false);

  /** Lignes ayant au moins deux trimestres : les seules qu'on peut réaffecter. */
  groupesNomenclature = computed<GroupeNomenclature[]>(() => {
    const map = new Map<string, GroupeNomenclature>();
    for (const l of this.lignes()) {
      const key = cleLigne(l);
      if (!map.has(key)) {
        map.set(key, {
          nomenclatureCode: l.nomenclature.code,
          nomenclatureLibelle: l.nomenclature.libelle,
          nomActivite: l.nomActivite,
          directionCode: l.direction.code,
          directionPublicId: l.direction.publicId!,
          lignes: [],
          totalPrevisionnel: 0
        });
      }
      const g = map.get(key)!;
      g.lignes.push(l);
      g.totalPrevisionnel += l.montantPrevisionnel || 0;
    }
    return Array.from(map.values()).filter(g => g.lignes.length >= 2);
  });

  readonly groupeCle = (g: GroupeNomenclature) => cleLigne(g.lignes[0]);
  readonly groupeTexte = (g: GroupeNomenclature) =>
    `${g.nomenclatureCode} ${g.nomenclatureLibelle} ${g.nomActivite} ${g.directionCode}`;

  readonly formatAmount = formatAmount;
  readonly getTrimestreLabel = trimestreLabel;

  ngOnInit(): void {
    this.loadReaffectations();
  }

  getTrimestreLabelFromIds(ids?: string[]): string {
    return trimestreLabelFromIds(ids, this.trimestres());
  }

  selectGroupe(g: GroupeNomenclature) {
    this.selectedGroupe.set(g);
    this.intraSourceId.set('');
    this.intraCibleId.set('');
    this.intraForm.reset();
  }

  clearGroupe() {
    this.selectedGroupe.set(null);
    this.groupeCtrl.reset('');
    this.intraSourceId.set('');
    this.intraCibleId.set('');
    this.intraForm.reset();
  }

  get intraSourceLigne(): LigneBudgetaireDTO | null {
    const g = this.selectedGroupe();
    return (g && this.intraSourceId()) ? g.lignes.find(l => l.publicId === this.intraSourceId()) || null : null;
  }

  get intraCibleLigne(): LigneBudgetaireDTO | null {
    const g = this.selectedGroupe();
    return (g && this.intraCibleId()) ? g.lignes.find(l => l.publicId === this.intraCibleId()) || null : null;
  }

  get intraDispoSource(): number {
    const l = this.intraSourceLigne;
    return l ? l.montantPrevisionnel - (l.montantExecute || 0) : 0;
  }

  get intraMemesTrimestres(): boolean {
    const source = this.intraSourceLigne;
    const cible = this.intraCibleLigne;
    return !!source && !!cible && memesTrimestres(source, cible);
  }

  get intraValide(): boolean {
    const montant = this.intraForm.value.montant ?? 0;
    const srcId = this.intraSourceId();
    const cblId = this.intraCibleId();
    return !!srcId && !!cblId && srcId !== cblId && !this.intraMemesTrimestres
           && montant > 0 && montant <= this.intraDispoSource;
  }

  selectIntraSource(l: LigneBudgetaireDTO) {
    this.intraSourceId.set(l.publicId!);
    this.intraForm.patchValue({ nouvelleQuantiteSource: l.quantite });
  }

  selectIntraCible(l: LigneBudgetaireDTO) {
    this.intraCibleId.set(l.publicId!);
    this.intraForm.patchValue({ nouvelleQuantiteCible: l.quantite });
  }

  submitIntraVirement() {
    if (!this.intraValide) return;
    this.showIntraModal.set(false);
    this.showIntraConfirm.set(true);
  }

  confirmIntraVirement() {
    this.showIntraConfirm.set(false);
    this.loadingIntra.set(true);
    this.erreur.emit('');

    const data = this.intraForm.getRawValue();
    const dto: AmenagementBudgetaireDTO = {
      type: 'VIREMENT_INTRA_LIGNE',
      sourcePublicId: this.intraSourceId(),
      ciblePublicId: this.intraCibleId(),
      montant: data.montant!,
      exercicePublicId: this.exercicePublicId(),
      nouvelleQuantiteSource: data.nouvelleQuantiteSource ?? undefined,
      nouvelleQuantiteCible: data.nouvelleQuantiteCible ?? undefined
    };

    this.amenagementService.creer(dto).subscribe({
      next: () => {
        this.loadingIntra.set(false);
        this.succes.emit('Votre demande de réaffectation a été soumise à l\'OD pour validation.');
        this.clearGroupe();
        this.loadReaffectations();
      },
      error: (err) => {
        this.loadingIntra.set(false);
        this.erreur.emit(err.error?.message || 'Erreur lors de la soumission.');
      }
    });
  }

  loadReaffectations() {
    this.loadingReaffectations.set(true);
    this.amenagementService.getAll(this.exercicePublicId(), 'VIREMENT_INTRA_LIGNE').subscribe({
      next: (page) => { this.reaffectations.set(trierAmenagementsParStatut(page.content)); this.loadingReaffectations.set(false); },
      error: () => this.loadingReaffectations.set(false)
    });
  }
}
