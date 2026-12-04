import { Component, HostListener, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LigneBudgetaireCreateDTO, LigneBudgetaireDTO } from '../../../models/ligne-budgetaire.model';
import { NomenclatureDTO } from '../../../models/nomenclature.model';
import { TrimestreDTO } from '../../../services/trimestre.service';
import { LigneBudgetaireService } from '../../../services/ligne-budgetaire.service';
import { DirectionDTO } from '../../../../iam/models/direction.model';
import { formatAmount, montantLigne } from '../../../utils/budget-format';
import { SearchSelectComponent } from '../../../../shared/components/search-select/search-select';
import { ImputationSelectComponent } from '../../imputation-select/imputation-select';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { MontantDirective } from '../../../../shared/directives/montant';

/**
 * Saisie en lot des prévisions : on compose un « panier » de lignes (une par trimestre coché),
 * puis on l'enregistre en une fois. Le composant possède son formulaire ; la page lui fournit
 * le contexte (exercice, trimestres, directions) et revient à la liste quand il se ferme.
 */
@Component({
  selector: 'app-saisie-lot',
  standalone: true,
  imports: [MontantDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule, SearchSelectComponent, ImputationSelectComponent],
  templateUrl: './saisie-lot.html',
  styleUrl: './saisie-lot.scss'
})
export class SaisieLotComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly ligneService = inject(LigneBudgetaireService);

  exercicePublicId = input.required<string>();
  trimestres = input.required<TrimestreDTO[]>();
  directions = input.required<DirectionDTO[]>();
  /** Direction de l'utilisateur connecté : préremplie hors vue globale, et repli à l'enregistrement. */
  directionUtilisateurId = input<string | undefined>();
  vueGlobale = input(false);
  /** Direction imposée (agent de direction) : affichée en lecture seule. */
  directionFixe = input(false);
  userDirectionName = input('');
  /** Trimestre présélectionné (filtre actif de la liste). */
  trimestreInitialId = input('');
  /** Retour à la liste (après enregistrement ou abandon). */
  closed = output<void>();

  /** Ligne de nomenclature choisie dans la cascade (reprise dans le panier). */
  nomChoisie = signal<NomenclatureDTO | null>(null);
  readonly directionId    = (d: DirectionDTO) => d.publicId!;
  readonly directionLabel = (d: DirectionDTO) => `${d.code} - ${d.name}`;

  sessionLines     = signal<Partial<LigneBudgetaireDTO>[]>([]);
  formTrimestreIds = signal<Set<string>>(new Set());
  noTrimestreError = signal(false);
  showConfirmModal = signal(false);
  showQuitterConfirm = signal(false);
  formSaving       = signal(false);
  saveError        = signal<string | null>(null);

  elaborationForm!: FormGroup;

  grandTotal = computed(() => this.sessionLines().reduce((s, l) => s + (l.montantPrevisionnel || 0), 0));

  readonly formatAmount = formatAmount;
  readonly montantLigne = montantLigne;

  ngOnInit(): void {
    const quantites: Record<string, unknown> = {};
    const prixUnitaires: Record<string, unknown> = {};
    for (const t of this.trimestres()) {
      quantites[t.publicId!] = [1, [Validators.min(0)]];
      prixUnitaires[t.publicId!] = [0, [Validators.min(0)]];
    }
    this.elaborationForm = this.fb.group({
      nomenclaturePublicId: ['', [Validators.required]],
      directionPublicId:    [this.vueGlobale() ? '' : (this.directionUtilisateurId() ?? ''), [Validators.required]],
      quantites:            this.fb.group(quantites),
      prixUnitaires:        this.fb.group(prixUnitaires),
      isHorsBudget:         [false],
      justification:        ['', [Validators.required, Validators.minLength(10), Validators.maxLength(255)]] // reprise comme nom d'activité (255 max)
    });

    const triId = this.trimestreInitialId();
    if (triId) this.assurerChampsTrimestre(triId);
    this.formTrimestreIds.set(triId ? new Set([triId]) : new Set());
  }

  get sumTrimestres(): number {
    const quantites = this.elaborationForm.get('quantites')?.value || {};
    const prixUnitaires = this.elaborationForm.get('prixUnitaires')?.value || {};
    return Object.keys(quantites)
      .filter(id => this.isFormTrimestreSelected(id))
      .reduce((sum: number, key: string) => sum + montantLigne(quantites[key], prixUnitaires[key]), 0);
  }

  // ── Trimestres cochés ─────────────────────────────────────────────────────
  toggleFormTrimestre(id: string): void {
    this.assurerChampsTrimestre(id);
    this.noTrimestreError.set(false);
    this.formTrimestreIds.update(s => {
      const next = new Set(s);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }
  /**
   * Les trimestres arrivent du serveur après l'ouverture possible du formulaire :
   * les champs quantité / prix d'un trimestre sont créés au besoin, au moment où on le coche.
   */
  private assurerChampsTrimestre(id: string): void {
    const quantites = this.elaborationForm.get('quantites') as FormGroup;
    const prixUnitaires = this.elaborationForm.get('prixUnitaires') as FormGroup;
    if (!quantites.contains(id)) quantites.addControl(id, this.fb.control(1, Validators.min(0)));
    if (!prixUnitaires.contains(id)) prixUnitaires.addControl(id, this.fb.control(0, Validators.min(0)));
  }

    isFormTrimestreSelected(id: string): boolean { return this.formTrimestreIds().has(id); }

  /** Ce qui manque pour pouvoir ajouter la ligne au lot (affiché sous le bouton désactivé). */
  get champsManquants(): string[] {
    const f = this.elaborationForm;
    const manquants: string[] = [];
    if (f.get('directionPublicId')?.invalid) manquants.push('direction bénéficiaire');
    if (f.get('nomenclaturePublicId')?.invalid) manquants.push('classification budgétaire');
    const justif = f.get('justification');
    if (justif?.hasError('required')) manquants.push('objet et justification');
    else if (justif?.hasError('minlength')) manquants.push('justification (10 caractères minimum)');
    else if (justif?.hasError('maxlength')) manquants.push('justification (255 caractères maximum)');
    if (this.formTrimestreIds().size === 0) manquants.push('au moins un trimestre');
    return manquants;
  }

  // ── Panier ────────────────────────────────────────────────────────────────
  /** Ajoute au panier une ligne par trimestre coché dont la quantité est positive. */
  addToSession(): void {
    if (this.elaborationForm.invalid) {
      this.elaborationForm.markAllAsTouched();
      return;
    }
    const quantites = this.elaborationForm.get('quantites') as FormGroup;
    const prixUnitaires = this.elaborationForm.get('prixUnitaires') as FormGroup;
    const retenus = this.trimestres().filter(t =>
      this.isFormTrimestreSelected(t.publicId!) && (quantites.get(t.publicId!)?.value || 0) > 0);

    if (retenus.length === 0) {
      this.noTrimestreError.set(true);
      return;
    }
    this.noTrimestreError.set(false);
    const data = this.elaborationForm.getRawValue();

    const nouvelles = retenus.map(tri => {
      const qty = quantites.get(tri.publicId!)?.value || 0;
      const pu = prixUnitaires.get(tri.publicId!)?.value || 0;
      return {
        nomenclature:        this.nomChoisie() ?? undefined,
        direction:           this.directions().find(d => d.publicId === data.directionPublicId),
        trimestrePublicIds:  [tri.publicId!],
        trimestres:          [tri],
        quantite:            qty,
        prixUnitaire:        pu,
        justification:       data.justification,
        nomActivite:         data.justification, // l'objet saisi est le nom de l'activité
        isHorsBudget:        data.isHorsBudget,
        montantPrevisionnel: qty * pu,
        exercicePublicId:    this.exercicePublicId()
      } as Partial<LigneBudgetaireDTO>;
    });
    this.sessionLines.update(lines => [...lines, ...nouvelles]);

    // Réinitialisation partielle : la classification et la direction restent pour la ligne suivante.
    Object.keys(quantites.controls).forEach(key => quantites.get(key)?.setValue(1));
    Object.keys(prixUnitaires.controls).forEach(key => prixUnitaires.get(key)?.setValue(0));
    this.formTrimestreIds.set(new Set());
    this.elaborationForm.patchValue({ isHorsBudget: false, justification: '' });
  }

  removeFromSession(index: number): void {
    this.sessionLines.update(lines => lines.filter((_, i) => i !== index));
  }

  clearSession(): void { this.sessionLines.set([]); }

  // ── Protection du lot non enregistré ──────────────────────────────────────
  /** Vrai tant que le lot contient des lignes non enregistrées. */
  readonly lotNonEnregistre = computed(() => this.sessionLines().length > 0);

  /** « Retour à la liste » : confirmation si le lot n'est pas vide. */
  demanderRetour(): void {
    if (this.lotNonEnregistre()) this.showQuitterConfirm.set(true);
    else this.closed.emit();
  }
  annulerQuitter(): void   { this.showQuitterConfirm.set(false); }
  confirmerQuitter(): void {
    this.showQuitterConfirm.set(false);
    this.sessionLines.set([]);
    this.closed.emit();
  }

  /** Fermeture ou rechargement de l'onglet : avertissement natif du navigateur. */
  @HostListener('window:beforeunload', ['$event'])
  avantDechargement(event: BeforeUnloadEvent): void {
    if (this.lotNonEnregistre()) event.preventDefault();
  }

  openConfirmModal(): void   { if (this.sessionLines().length > 0) this.showConfirmModal.set(true); }
  cancelConfirmModal(): void { this.showConfirmModal.set(false); }

  saveAll(): void {
    this.showConfirmModal.set(false);
    this.formSaving.set(true);
    this.saveError.set(null);

    const payload: LigneBudgetaireCreateDTO[] = this.sessionLines().map(l => ({
      nomenclature:        { publicId: l.nomenclature?.publicId },
      // Direction choisie ; le serveur refuse une direction hors du périmètre de l'utilisateur.
      direction:           { publicId: l.direction?.publicId || this.directionUtilisateurId() },
      exercicePublicId:    this.exercicePublicId(),
      trimestrePublicIds:  l.trimestrePublicIds || [],
      quantite:            l.quantite || 0,
      prixUnitaire:        l.prixUnitaire || 0,
      montantPrevisionnel: l.montantPrevisionnel || 0,
      justification:       l.justification,
      nomActivite:         l.nomActivite || l.justification || 'Activite',
      isHorsBudget:        l.isHorsBudget || false
    }));

    this.ligneService.createBulk(payload).subscribe({
      next: () => {
        this.formSaving.set(false);
        this.sessionLines.set([]);
        this.closed.emit();
      },
      error: err => {
        this.formSaving.set(false);
        this.saveError.set(err?.error?.message || 'Vérifiez que toutes les données sont correctes.');
      }
    });
  }
}
