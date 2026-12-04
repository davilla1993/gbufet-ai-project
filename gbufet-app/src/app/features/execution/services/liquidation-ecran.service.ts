import { Injectable, WritableSignal, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from '../../auth/services/auth.service';
import { ExerciceService } from '../../budget/services/exercice.service';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../budget/models/exercice.model';
import { DirectionService } from '../../iam/services/direction.service';
import { DirectionDTO } from '../../iam/models/direction.model';
import { LiquidationDTO } from '../models/liquidation.model';
import { LiquidationService } from './liquidation.service';
import {
  DroitsLiquidation, Tab, cibleRejet, cibleValidation, estModifiable, estSelectionnable, messageValidation,
  peutValider, selectionActive as regleSelectionActive, statutsOnglet, totalMontants
} from '../components/liquidation/liquidation-regles';

/**
 * État et actions de l'écran des liquidations (exercice, filtres, onglet, page chargée, sélection).
 * Fourni par le composant de l'écran (providers) : il disparaît avec lui.
 * Les règles pures sont dans liquidation-regles.ts ; les fenêtres modales restent au composant.
 */
@Injectable()
export class LiquidationEcranService {
  private readonly liquidationService = inject(LiquidationService);
  private readonly exerciceService = inject(ExerciceService);
  private readonly directionService = inject(DirectionService);
  private readonly authService = inject(AuthService);

  // ── Onglet, filtres et données ────────────────────────────────────────────
  readonly activeTab = signal<Tab>('PENDING');
  readonly exercices = signal<ExerciceBudgetaireDTO[]>([]);
  readonly directions = signal<DirectionDTO[]>([]);
  // L'onglet est filtré par le serveur (statutsOnglet) : la page reçue est déjà celle de l'onglet.
  readonly liquidations = signal<LiquidationDTO[]>([]);
  readonly selectedExerciceId = signal('');
  readonly filterDirection = signal('');
  readonly filterTrimestre = signal('');
  /** Recherche libre (référence, objet, prestataire, nature, code de ligne), dans l'onglet affiché. */
  readonly filterRecherche = signal('');
  private rechercheTimer?: ReturnType<typeof setTimeout>;
  readonly loading = signal(false);
  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly selectedIds = signal(new Set<string>());

  // ── États des actions et retours (bandeau sous la barre d'actions) ────────
  readonly submitting = signal(false);
  readonly validating = signal(false);
  readonly rejecting = signal(false);
  readonly deleting = signal(false);
  readonly actionSuccess = signal<string | null>(null);
  /** Le retour affiché appelle une suite (dépassement en attente du TGE) : bandeau orange et non vert. */
  readonly actionAttention = signal(false);
  readonly actionError = signal<string | null>(null);
  private successTimer?: ReturnType<typeof setTimeout>;

  // ── Droits ────────────────────────────────────────────────────────────────
  readonly droits = computed<DroitsLiquidation>(() => ({
    canCreate: this.authService.hasPermission('liquidation:write'),
    canSubmit: this.authService.hasPermission('liquidation:submit'),
    canValidate: this.authService.hasPermission('liquidation:validate'),
    canApprove: this.authService.hasPermission('liquidation:approve')
  }));

  readonly selectionActive = computed(() => regleSelectionActive(this.droits(), this.activeTab()));
  readonly roleLabel = computed(() => this.authService.currentUser()?.profilActif?.libelle ?? '');

  /** Année de l'exercice choisi : le formulaire de saisie en charge les trimestres. */
  readonly anneeSelectionnee = computed(() =>
    this.exercices().find(e => e.publicId === this.selectedExerciceId())?.annee
  );

  // ── Sélection ─────────────────────────────────────────────────────────────
  readonly selectedCount = computed(() => this.selectedIds().size);

  readonly selectableIds = computed(() => {
    const tab = this.activeTab();
    const droits = this.droits();
    return new Set(this.liquidations().filter(l => estSelectionnable(l, tab, droits)).map(l => l.publicId!));
  });
  readonly editableIds = computed(() => {
    const droits = this.droits();
    return new Set(this.liquidations().filter(l => estModifiable(l, droits)).map(l => l.publicId!));
  });
  readonly allSelectableSelected = computed(() => {
    const sel = this.selectableIds();
    return sel.size > 0 && [...sel].every(id => this.selectedIds().has(id));
  });

  readonly selectedList = computed(() =>
    this.liquidations().filter(l => this.selectedIds().has(l.publicId!))
  );
  readonly totalMontantSelected = computed(() => totalMontants(this.selectedList()));

  // ── Règles de l'action en cours, selon la sélection ───────────────────────
  readonly canValidate = computed(() => this.selectedCount() > 0 && peutValider(this.selectedList()));
  readonly canReject = computed(() => this.selectedCount() === 1);
  readonly nextValidCode = computed(() => cibleValidation(this.selectedList()));
  readonly rejectCode = computed(() => cibleRejet(this.selectedList()));

  // ── Initialisation ────────────────────────────────────────────────────────
  init(): void {
    this.directionService.getAll().subscribe(data => this.directions.set(data));
    this.exerciceService.getAll(0, 50).subscribe(data => {
      this.exercices.set(data.content);
      const open = data.content.find(e => e.statut === ExerciceStatus.OUVERT);
      if (open?.publicId) {
        this.selectedExerciceId.set(open.publicId);
        this.charger();
      }
    });
  }

  // ── Chargement, onglets et filtres ────────────────────────────────────────
  charger(page: number = 0): void {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId) return;
    this.loading.set(true);
    const dir = this.filterDirection() || undefined;
    const tri = this.filterTrimestre() ? +this.filterTrimestre() : undefined;
    const statuts = statutsOnglet(this.activeTab(), this.droits());
    // Profil hors circuit : aucun onglet ne le concerne
    if (statuts.length === 0) {
      this.liquidations.set([]);
      this.totalPages.set(0);
      this.loading.set(false);
      return;
    }
    const recherche = this.filterRecherche().trim() || undefined;
    this.liquidationService.getAll(page, 20, exerciceId, statuts.join(','), dir, tri, recherche).subscribe({
      next: data => {
        this.liquidations.set(data.content);
        this.currentPage.set(data.page.number);
        this.totalPages.set(data.page.totalPages);
        this.selectedIds.set(new Set());
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  setTab(tab: Tab): void {
    this.activeTab.set(tab);
    this.selectedIds.set(new Set());
    this.charger();
  }

  changerExercice(exercicePublicId: string): void {
    this.selectedExerciceId.set(exercicePublicId);
    this.selectedIds.set(new Set());
    this.charger();
  }

  changerDirection(directionPublicId: string): void {
    this.filterDirection.set(directionPublicId);
    this.selectedIds.set(new Set());
    this.charger();
  }

  changerTrimestre(trimestre: string): void {
    this.filterTrimestre.set(trimestre);
    this.selectedIds.set(new Set());
    this.charger();
  }

  /** Recherche relancée 300 ms après la dernière frappe (pas une requête par caractère). */
  changerRecherche(texte: string): void {
    this.filterRecherche.set(texte);
    clearTimeout(this.rechercheTimer);
    this.rechercheTimer = setTimeout(() => {
      this.selectedIds.set(new Set());
      this.charger();
    }, 300);
  }

  // ── Sélection ─────────────────────────────────────────────────────────────
  toggleSelect(id: string): void {
    this.selectedIds.update(current => {
      const next = new Set(current);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  toggleSelectAll(): void {
    if (this.allSelectableSelected()) {
      this.selectedIds.set(new Set());
    } else {
      this.selectedIds.set(new Set(this.selectableIds()));
    }
  }

  // ── Actions sur la sélection ──────────────────────────────────────────────
  /** Soumission CDFM (C1 → C2). */
  soumettre(): void {
    const count = this.selectedCount();
    this.executerAction(
      this.submitting,
      this.liquidationService.bulkChangerStatut(Array.from(this.selectedIds()), 'C2'),
      () => this.notifierSucces(`${count} liquidation(s) soumise(s) avec succès.`),
      'Une erreur est survenue lors de la soumission.'
    );
  }

  /** Validation OD (C2 → C3A) ou approbation OP (C3A → C4A). */
  valider(): void {
    const count = this.selectedCount();
    const cible = this.nextValidCode();
    this.executerAction(
      this.validating,
      this.liquidationService.bulkChangerStatut(Array.from(this.selectedIds()), cible),
      result => {
        const enAttenteTGE = result.filter(l => l.statutCode === 'C4T').length;
        this.notifierSucces(messageValidation(count, cible, enAttenteTGE), enAttenteTGE > 0);
      },
      'Une erreur est survenue lors de la validation.'
    );
  }

  /** Rejet individuel et motivé de la liquidation cochée ; faux s'il n'y en a aucune. */
  rejeter(motif: string): boolean {
    const id = Array.from(this.selectedIds())[0];
    if (!id) return false;
    this.executerAction(
      this.rejecting,
      this.liquidationService.changerStatut(id, this.rejectCode(), motif),
      () => this.notifierSucces('Liquidation rejetée avec succès.'),
      'Une erreur est survenue lors du rejet.'
    );
    return true;
  }

  /** Suppression d'un brouillon (C1) ; `apres` est appelé dans tous les cas (succès ou erreur). */
  supprimer(liquidation: LiquidationDTO, apres: () => void): void {
    if (!liquidation.publicId) return;
    this.deleting.set(true);
    this.liquidationService.delete(liquidation.publicId).subscribe({
      next: () => {
        this.deleting.set(false);
        apres();
        this.notifierSucces('Liquidation supprimée.');
        this.charger();
      },
      error: err => {
        this.deleting.set(false);
        apres();
        this.notifierErreur(err, 'Une erreur est survenue lors de la suppression.');
      }
    });
  }

  /**
   * `attention` : l'action a abouti mais n'est pas terminée (dépassement en attente du TGE) — bandeau
   * orange, affiché jusqu'à fermeture (✕) ou jusqu'à l'action suivante.
   */
  notifierSucces(message: string, attention = false): void {
    this.actionError.set(null);
    this.actionAttention.set(attention);
    this.actionSuccess.set(message);
    clearTimeout(this.successTimer);
    if (!attention) this.successTimer = setTimeout(() => this.actionSuccess.set(null), 5000);
  }

  private notifierErreur(err: HttpErrorResponse, messageParDefaut: string): void {
    this.actionSuccess.set(null);
    this.actionError.set(err?.error?.message || messageParDefaut);
  }

  /** Appel au serveur : retour d'état, message de succès puis rechargement, ou message d'erreur. */
  private executerAction<T>(
    enCours: WritableSignal<boolean>,
    requete: Observable<T>,
    surSucces: (resultat: T) => void,
    messageErreurParDefaut: string
  ): void {
    enCours.set(true);
    requete.subscribe({
      next: resultat => {
        enCours.set(false);
        surSucces(resultat);
        this.charger();
      },
      error: err => {
        enCours.set(false);
        this.notifierErreur(err, messageErreurParDefaut);
      }
    });
  }
}
