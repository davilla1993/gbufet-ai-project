import { Component, OnInit, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { switchMap } from 'rxjs';
import { LiquidationDTO } from '../../../models/liquidation.model';
import { ChangementsPieces } from '../../../models/piece-justificative.model';
import { LiquidationService } from '../../../services/liquidation.service';
import { TrimestreDTO, TrimestreService } from '../../../../budget/services/trimestre.service';
import { OBJET_MAX, appliquerValidateursType, numeroTrimestreOuvert } from '../liquidation-regles';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { PiecesSaisieComponent } from '../pieces/pieces-saisie/pieces-saisie';
import { PieceJustificativeService } from '../../../services/piece-justificative.service';
import { ToastService } from '../../../../../core/services/toast.service';
import { MontantDirective } from '../../../../shared/directives/montant';

/**
 * Modification d'un brouillon de liquidation (C1) : montant, date, pièces justificatives (numéros et
 * fichiers, appliqués ensemble à l'enregistrement), observation. Le trimestre
 * n'est pas à choisir : comme à la création, c'est le trimestre ouvert (le serveur n'en accepte pas d'autre).
 */
@Component({
  selector: 'app-liquidation-edit-modal',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, PiecesSaisieComponent],
  templateUrl: './liquidation-edit-modal.html',
  styleUrl: './liquidation-edit-modal.scss'
})
export class LiquidationEditModalComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly liquidationService = inject(LiquidationService);
  private readonly trimestreService = inject(TrimestreService);
  private readonly pieceService = inject(PieceJustificativeService);
  private readonly toast = inject(ToastService);
  /** Pièces justificatives : leurs changements de fichiers sont appliqués après l'enregistrement. */
  private readonly pieces = viewChild.required<PiecesSaisieComponent>('pieces');

  liquidation = input.required<LiquidationDTO>();
  /** Année de l'exercice affiché : ses trimestres donnent le trimestre ouvert. */
  annee = input.required<number>();
  /** Liquidation enregistrée : la page affiche le succès et recharge la liste. */
  saved = output<void>();
  closed = output<void>();

  readonly form = this.fb.group({
    montant:            [null as number | null, [Validators.required, Validators.min(1)]],
    trimestre:          [null as number | null, [Validators.required]],
    dateLiquidation:    [null as string | null, [Validators.required]],
    numeroBonCommande:  [''],
    numeroBonLivraison: [''],
    numeroFacture:      [''],
    autrePiece:         [''],
    observation:        [''],
    beneficiaire:       [''],
    objet:              [''],
    prestairePublicId:  ['']
  });
  readonly objetMax = OBJET_MAX;

  saving = signal(false);
  error = signal('');
  trimestres = signal<TrimestreDTO[]>([]);
  trimestresCharges = signal(false);
  erreurTrimestres = signal(false);
  readonly trimestreOuvert = computed<number | null>(() => numeroTrimestreOuvert(this.trimestres()));

  ngOnInit(): void {
    const l = this.liquidation();
    this.form.patchValue({
      montant: l.montant,
      trimestre: l.trimestre,
      dateLiquidation: l.dateLiquidation,
      numeroBonCommande: l.numeroBonCommande ?? '',
      numeroBonLivraison: l.numeroBonLivraison ?? '',
      numeroFacture: l.numeroFacture ?? '',
      autrePiece: l.autrePiece ?? '',
      observation: l.observation ?? '',
      beneficiaire: l.beneficiaire ?? '',
      objet: l.objet ?? '',
      prestairePublicId: l.prestairePublicId ?? ''
    });
    appliquerValidateursType(this.form, l.typeLiquidation);

    this.trimestreService.getByAnnee(this.annee()).subscribe({
      next: trimestres => {
        this.trimestres.set(trimestres);
        this.trimestresCharges.set(true);
        this.form.patchValue({ trimestre: this.trimestreOuvert() });
      },
      error: () => {
        // Trimestre inconnu : le formulaire devient invalide, l'enregistrement est impossible
        this.erreurTrimestres.set(true);
        this.form.patchValue({ trimestre: null });
      }
    });
  }

  confirm(): void {
    const l = this.liquidation();
    if (!l.publicId || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const data = this.form.getRawValue();
    const payload: LiquidationDTO = {
      lignePublicId: l.lignePublicId,
      typeLiquidation: l.typeLiquidation,
      montant: data.montant!,
      trimestre: data.trimestre!,
      dateLiquidation: data.dateLiquidation!,
      numeroBonCommande: data.numeroBonCommande || undefined,
      numeroBonLivraison: data.numeroBonLivraison || undefined,
      numeroFacture: data.numeroFacture || undefined,
      autrePiece: data.autrePiece || undefined,
      observation: data.observation || undefined,
      beneficiaire: data.beneficiaire || undefined,
      objet: l.typeLiquidation === 'PRESTATION_EXTERNE' ? data.objet?.trim() || undefined : undefined,
      prestairePublicId: data.prestairePublicId || undefined
    };
    // Ordre imposé par le serveur (une pièce qui a un fichier garde son numéro) : les fichiers retirés
    // d'abord, puis la liquidation (numéros vidés), puis les nouveaux fichiers (numéros renseignés).
    const { envoyer, retirer } = this.pieces().changements();
    const id = l.publicId;
    this.pieceService.appliquer(id, { envoyer: [], retirer }).pipe(
      switchMap(() => this.liquidationService.update(id, payload))
    ).subscribe({
      next: () => this.appliquerPieces(id, { envoyer, retirer: [] }),
      error: err => { this.saving.set(false); this.error.set(err?.error?.message || 'Erreur.'); }
    });
  }

  /**
   * Fichiers ajoutés, remplacés ou retirés, une fois la liquidation enregistrée. Un refus n'annule pas
   * l'enregistrement déjà fait : l'agent en est prévenu et peut reprendre le fichier.
   */
  private appliquerPieces(liquidationId: string, changements: ChangementsPieces): void {
    this.pieceService.appliquer(liquidationId, changements).subscribe({
      next: () => { this.saving.set(false); this.saved.emit(); },
      error: err => {
        const motif = err?.error?.message || 'envoi impossible';
        this.toast.show(`Modifications enregistrées, mais un fichier n'a pas été pris en compte (${motif}).`, 'warning', 12000);
        this.saving.set(false);
        this.saved.emit();
      }
    });
  }
}
