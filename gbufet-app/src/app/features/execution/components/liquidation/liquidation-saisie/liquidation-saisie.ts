import { Component, DestroyRef, OnInit, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { LigneBudgetaireDTO } from '../../../../budget/models/ligne-budgetaire.model';
import { LigneBudgetaireService } from '../../../../budget/services/ligne-budgetaire.service';
import { TrimestreDTO, TrimestreService } from '../../../../budget/services/trimestre.service';
import { LiquidationDTO, TypeLiquidation } from '../../../models/liquidation.model';
import { PrestaireDTO } from '../../../models/prestataire.model';
import { LiquidationService } from '../../../services/liquidation.service';
import { PrestaireService } from '../../../services/prestataire.service';
import { formatAmount, prestataireLabel, statutBadgeClass, statutLibelleCourt } from '../../../utils/liquidation-format';
import { OBJET_MAX, appliquerValidateursType, numeroTrimestreOuvert } from '../liquidation-regles';
import { SearchSelectComponent } from '../../../../shared/components/search-select/search-select';
import { StatutLibellePipe } from '../../../../shared/pipes/statut-libelle.pipe';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';
import { ToastService } from '../../../../../core/services/toast.service';
import { PieceJustificativeService } from '../../../services/piece-justificative.service';
import { PiecesSaisieComponent } from '../pieces/pieces-saisie/pieces-saisie';

/**
 * Saisie d'une nouvelle liquidation (brouillon C1) sur une ligne adoptée ayant un trimestre ouvert.
 * Charge ses propres référentiels ; la page lui donne l'exercice et revient à la liste à la fermeture.
 */
@Component({
  selector: 'app-liquidation-saisie',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, SearchSelectComponent, StatutLibellePipe, PiecesSaisieComponent],
  templateUrl: './liquidation-saisie.html',
  styleUrl: './liquidation-saisie.scss'
})
export class LiquidationSaisieComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ligneService = inject(LigneBudgetaireService);
  private readonly trimestreService = inject(TrimestreService);
  private readonly prestaireService = inject(PrestaireService);
  private readonly liquidationService = inject(LiquidationService);
  private readonly pieceService = inject(PieceJustificativeService);
  private readonly toast = inject(ToastService);

  exercicePublicId = input.required<string>();
  annee = input.required<number>();
  /** Brouillon enregistré. */
  saved = output<void>();
  /** Abandon : retour à la liste. */
  closed = output<void>();

  lignes = signal<LigneBudgetaireDTO[]>([]);
  prestataires = signal<PrestaireDTO[]>([]);
  trimestres = signal<TrimestreDTO[]>([]);
  historique = signal<LiquidationDTO[]>([]);
  formLoading = signal(false);
  saving = signal(false);
  showConfirm = signal(false);
  showObjetPrevu = signal(false);
  errorMessage = signal('');
  /** Pièces justificatives : leurs fichiers sont envoyés une fois le brouillon créé. */
  private readonly pieces = viewChild.required<PiecesSaisieComponent>('pieces');

  readonly liquidationForm = this.fb.group({
    lignePublicId:      ['', [Validators.required]],
    typeLiquidation:    ['PRESTATION_EXTERNE' as TypeLiquidation, [Validators.required]],
    prestairePublicId:  [''],
    objet:              [''],
    beneficiaire:       [''],
    montant:            [null as number | null, [Validators.required, Validators.min(1)]],
    numeroBonCommande:  [''],
    numeroBonLivraison: [''],
    numeroFacture:      [''],
    autrePiece:         [''],
    trimestre:          [null as number | null, [Validators.required]],
    dateLiquidation:    [new Date().toISOString().split('T')[0], [Validators.required]],
    observation:        ['']
  });

  // ── Sélecteur de ligne (recherche par direction, code ou libellé) ─────────
  readonly prestataireId = (p: PrestaireDTO) => p.publicId!;
  readonly prestataireTexte = (p: PrestaireDTO) => [prestataireLabel(p), p.identifiantFiscal, p.numeroPiece, p.telephone]
    .filter(Boolean).join(' ');
  readonly ligneId = (l: LigneBudgetaireDTO) => l.publicId!;
  readonly ligneDirection = (l: LigneBudgetaireDTO) => l.direction.code;
  readonly ligneTexte = (l: LigneBudgetaireDTO) =>
    `${l.direction.code} ${l.direction.name} ${l.nomenclature.code} ${l.nomenclature.libelle}`;

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;
  readonly statutLibelleCourt = statutLibelleCourt;
  readonly objetMax = OBJET_MAX;
  readonly prestataireLabel = prestataireLabel;

  ngOnInit(): void {
    appliquerValidateursType(this.liquidationForm, 'PRESTATION_EXTERNE');
    this.liquidationForm.controls.typeLiquidation.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(type => appliquerValidateursType(this.liquidationForm, type ?? 'PRESTATION_EXTERNE'));

    this.prestaireService.getActifs().subscribe(data => this.prestataires.set(data));

    // Les trimestres d'abord : seules les lignes adoptées ayant un trimestre ouvert sont proposées.
    this.formLoading.set(true);
    forkJoin({
      trimestres: this.trimestreService.getByAnnee(this.annee()),
      lignes: this.ligneService.getByExercice(this.exercicePublicId(), 0, 500)
    }).subscribe({
      next: ({ trimestres, lignes }) => {
        this.trimestres.set(trimestres);
        this.liquidationForm.patchValue({ trimestre: this.trimestreOuvert() });
        this.lignes.set(lignes.content.filter(l =>
          l.statut.code === 'D4A'
          && l.trimestrePublicIds.some(id => this.isTrimestreOpenById(id))));
        this.formLoading.set(false);
      },
      error: () => this.formLoading.set(false)
    });
  }

  // ── Trimestres ────────────────────────────────────────────────────────────
  private isTrimestreOpenById(trimestrePublicId: string | undefined): boolean {
    return !!trimestrePublicId && this.trimestres().find(t => t.publicId === trimestrePublicId)?.statut === 'OUVERT';
  }

  /** Numéro (1 à 4) du trimestre ouvert — un seul à la fois — repris d'office comme trimestre de la dépense. */
  readonly trimestreOuvert = computed<number | null>(() => numeroTrimestreOuvert(this.trimestres()));

  /** Libellés des trimestres de la ligne (« T1, T3 »), vide si inconnus. */
  trimestresLigne(l: LigneBudgetaireDTO): string {
    return l.trimestres.map(t => t.libelle).join(', ');
  }

  // ── Ligne choisie ─────────────────────────────────────────────────────────
  loadHistorique(): void {
    const l = this.ligneCourante;
    if (l?.publicId) {
      this.liquidationService.getByLigne(l.publicId).subscribe(h => this.historique.set(h));
    } else {
      this.historique.set([]);
    }
  }

  get ligneCourante(): LigneBudgetaireDTO | null {
    const id = this.liquidationForm.value.lignePublicId;
    return this.lignes().find(l => l.publicId === id) ?? null;
  }

  get disponible(): number {
    const l = this.ligneCourante;
    return l ? (l.montantPrevisionnel || 0) - (l.montantExecute || 0) : 0;
  }

  get montantValide(): boolean {
    const m = this.liquidationForm.value.montant;
    return !!m && m > 0 && m <= this.disponible;
  }

  get isPrestationExterne(): boolean { return this.liquidationForm.value.typeLiquidation === 'PRESTATION_EXTERNE'; }


  // ── Enregistrement ────────────────────────────────────────────────────────
  openConfirm(): void {
    if (this.liquidationForm.invalid || !this.montantValide) {
      this.liquidationForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    this.showConfirm.set(true);
  }
  cancelConfirm(): void { this.showConfirm.set(false); }

  confirmSave(): void {
    this.showConfirm.set(false);
    this.saving.set(true);
    const data = this.liquidationForm.getRawValue();
    const externe = data.typeLiquidation === 'PRESTATION_EXTERNE';
    const payload: LiquidationDTO = {
      lignePublicId: data.lignePublicId!,
      typeLiquidation: data.typeLiquidation!,
      prestairePublicId: externe ? data.prestairePublicId || undefined : undefined,
      objet: externe ? data.objet?.trim() || undefined : undefined,
      beneficiaire: externe ? undefined : data.beneficiaire || undefined,
      montant: data.montant!,
      numeroBonCommande: data.numeroBonCommande || undefined,
      numeroBonLivraison: data.numeroBonLivraison || undefined,
      numeroFacture: data.numeroFacture || undefined,
      autrePiece: data.autrePiece || undefined,
      trimestre: data.trimestre!, // trimestre de la dépense (pas celui de la ligne budgétaire)
      dateLiquidation: data.dateLiquidation!,
      observation: data.observation || undefined
    };
    this.liquidationService.create(payload).subscribe({
      next: creee => this.joindrePieces(creee),
      error: err => { this.saving.set(false); this.errorMessage.set(err?.error?.message || 'Une erreur est survenue.'); }
    });
  }

  /**
   * Envoie les fichiers choisis sur le brouillon créé. Un refus n'annule pas le brouillon, déjà
   * enregistré : l'agent en est prévenu et joint le fichier depuis la modification du brouillon.
   */
  private joindrePieces(creee: LiquidationDTO): void {
    const changements = this.pieces().changements();
    if (changements.envoyer.length === 0 || !creee.publicId) {
      this.terminer();
      return;
    }
    this.pieceService.appliquer(creee.publicId, changements).subscribe({
      next: () => this.terminer(),
      error: err => {
        const motif = err?.error?.message || 'envoi impossible';
        this.toast.show(`Brouillon enregistré, mais un fichier n'a pas été joint (${motif}). Joignez-le depuis la modification du brouillon.`, 'warning', 12000);
        this.terminer();
      }
    });
  }

  private terminer(): void {
    this.saving.set(false);
    this.saved.emit();
  }
}
