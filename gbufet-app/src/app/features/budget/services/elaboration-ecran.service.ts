import { Injectable, WritableSignal, computed, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../auth/services/auth.service';
import { DirectionService } from '../../iam/services/direction.service';
import { DirectionDTO } from '../../iam/models/direction.model';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../models/exercice.model';
import { LigneBudgetaireDTO } from '../models/ligne-budgetaire.model';
import { ExerciceService } from './exercice.service';
import { LigneBudgetaireService } from './ligne-budgetaire.service';
import { TrimestreDTO, TrimestreService } from './trimestre.service';
import {
  DroitsElaboration, Tab, aMontantNul, cibleRejet, cibleSoumission, cibleValidation, directionDemandee,
  estCorrigeable, estModifiable, estSelectionnable, trierParStatut, filtrerLignes, libelleConfirmationSoumission, peutRejeter, peutValider,
  repartitionParDirection, saisieBloquee as regleSaisieBloquee, selectionActive as regleSelectionActive,
  totalPrevisionnel, visibleDansOnglet
} from '../components/elaboration/elaboration-regles';

/**
 * État et actions de l'écran d'élaboration (exercice, lignes chargées, filtres, sélection, onglet).
 * Fourni par le composant de l'écran (providers) : il disparaît avec lui.
 * Les règles pures sont dans elaboration-regles.ts ; les fenêtres modales restent au composant.
 */
@Injectable()
export class ElaborationEcranService {
  private readonly ligneService = inject(LigneBudgetaireService);
  private readonly exerciceService = inject(ExerciceService);
  private readonly directionService = inject(DirectionService);
  private readonly trimestreService = inject(TrimestreService);
  private readonly authService = inject(AuthService);

  // ── Onglet, filtres et données ────────────────────────────────────────────
  readonly activeTab = signal<Tab>('PENDING');
  readonly lignes = signal<LigneBudgetaireDTO[]>([]);
  readonly exercices = signal<ExerciceBudgetaireDTO[]>([]);
  readonly trimestres = signal<TrimestreDTO[]>([]);
  readonly directions = signal<DirectionDTO[]>([]);
  readonly userDirectionName = signal('');
  readonly selectedExerciceId = signal('');
  readonly selectedTrimestreId = signal('');
  readonly selectedDirectionIdFilter = signal('');
  readonly searchQuery = signal('');
  readonly loading = signal(false);
  readonly saisieOuverte = signal(true);
  readonly saisieLoading = signal(false);
  readonly selectedIds = signal(new Set<string>());

  // ── États des actions et retours ──────────────────────────────────────────
  readonly submitting = signal(false);
  readonly validating = signal(false);
  readonly rejecting = signal(false);
  readonly deleting = signal(false);
  readonly actionSuccess = signal<string | null>(null);
  readonly actionError = signal<string | null>(null);

  // ── Droits ────────────────────────────────────────────────────────────────
  readonly droits = computed<DroitsElaboration>(() => ({
    canSaisir: this.authService.hasPermission('budget:create'),
    canSubmit: this.authService.hasPermission('budget:submit'),
    canTransmit: this.authService.hasPermission('budget:transmit'),
    canReview: this.authService.hasPermission('budget:review'),
    canValidate: this.authService.hasPermission('budget:validate'),
    canAdopt: this.authService.hasPermission('budget:adopt'),
    canSaisirHorsDelai: this.authService.hasPermission('saisie:hors-delai'),
    canToggleSaisie: this.authService.hasPermission('saisie:controle'),
    canVoirTableauDeBordDirection: this.authService.hasPermission('dashboard:direction'),
    canHistorique: this.authService.hasPermission('ligne:historique'),
    canCorrigerRejet: this.authService.hasPermission('budget:corriger-rejet'),
    // Toutes directions : même permission que le cloisonnement côté serveur (DirectionScope).
    isGlobalView: this.authService.hasPermission('scope:all-directions'),
    directionId: this.authService.currentUser()?.directionPublicId
  }));

  readonly saisieBloquee = computed(() => regleSaisieBloquee(this.droits(), this.saisieOuverte()));
  readonly selectionActive = computed(() => regleSelectionActive(this.droits(), this.activeTab()));

  // ── Lignes affichées ──────────────────────────────────────────────────────
  readonly filteredLignes = computed(() => {
    const tab = this.activeTab();
    const droits = this.droits();
    return this.lignes().filter(l => visibleDansOnglet(l, tab, droits));
  });

  /** Lignes de l'onglet classées par avancement dans le circuit (D0 → D4A, puis les rejets). */
  readonly processedLignes = computed(() =>
    trierParStatut(filtrerLignes(this.filteredLignes(), this.searchQuery(), this.selectedTrimestreId())));

  readonly selectedExerciceLabel = computed(() => {
    const ex = this.exercices().find(e => e.publicId === this.selectedExerciceId());
    return ex ? `${ex.annee} – ${ex.libelle}` : '';
  });
  readonly selectedExerciceAnnee = computed(() =>
    this.exercices().find(e => e.publicId === this.selectedExerciceId())?.annee ?? null);

  // ── Sélection ─────────────────────────────────────────────────────────────
  // La sélection ne porte que sur les lignes affichées (onglet, trimestre, recherche) :
  // une ligne cochée puis masquée par un filtre n'est ni comptée ni envoyée au serveur.
  readonly selectedList = computed(() =>
    this.processedLignes().filter(l => this.selectedIds().has(l.publicId!))
  );
  readonly selectedVisibleIds = computed(() => new Set(this.selectedList().map(l => l.publicId!)));
  readonly selectedCount = computed(() => this.selectedList().length);

  readonly selectableRows = computed(() => {
    const tab = this.activeTab();
    const droits = this.droits();
    return this.processedLignes().filter(l => estSelectionnable(l, tab, droits));
  });
  readonly selectableIds = computed(() => new Set(this.selectableRows().map(l => l.publicId!)));
  readonly editableIds = computed(() => {
    const droits = this.droits();
    return new Set(this.processedLignes().filter(l => estModifiable(l, droits)).map(l => l.publicId!));
  });
  readonly corrigeableIds = computed(() => {
    const droits = this.droits();
    return new Set(this.processedLignes().filter(l => estCorrigeable(l, droits)).map(l => l.publicId!));
  });
  readonly allSelectableSelected = computed(() => {
    const sel = this.selectableIds();
    return sel.size > 0 && [...sel].every(id => this.selectedIds().has(id));
  });

  readonly totalMontantSelected = computed(() => totalPrevisionnel(this.selectedList()));
  readonly selectedByDirection = computed(() => repartitionParDirection(this.selectedList()));
  readonly hasZeroAmountInSelection = computed(() => aMontantNul(this.selectedList()));

  // ── Règles de l'action en cours, selon la sélection ───────────────────────
  readonly submitTargetCode = computed(() => cibleSoumission(this.selectedList()));
  readonly submitConfirmLabel = computed(() =>
    libelleConfirmationSoumission(this.submitTargetCode(), this.selectedCount())
  );
  readonly nextValidCode = computed(() => cibleValidation(this.selectedList()));
  readonly rejectCode = computed(() => cibleRejet(this.selectedList()));
  readonly canReject = computed(() => peutRejeter(this.droits(), this.selectedCount()));
  readonly canValidateAction = computed(() => peutValider(this.droits(), this.selectedList()));

  // ── Initialisation ────────────────────────────────────────────────────────
  init(): void {
    if (this.droits().canAdopt) this.activeTab.set('VALIDATED');
    this.loadDirections();
    this.exerciceService.getAll(0, 50).subscribe(data => {
      this.exercices.set(data.content);
      const open = data.content.find(e => e.statut === ExerciceStatus.OUVERT);
      if (open?.publicId) {
        this.selectedExerciceId.set(open.publicId);
        this.saisieOuverte.set(open.saisieOuverte !== false);
        this.changerExercice(open.publicId);
      }
    });
  }

  private loadDirections(): void {
    this.directionService.getAll().subscribe(dirs => {
      this.directions.set(dirs);

      const userDirId = this.authService.currentUser()?.directionPublicId || '';
      const found = dirs.find(d => d.publicId === userDirId);
      this.userDirectionName.set(found ? `${found.code} - ${found.name}` : 'Direction non définie');
    });
  }

  // ── Chargement et filtres ─────────────────────────────────────────────────
  loadLignes(): void {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId) return;
    this.loading.set(true);

    const dirId = directionDemandee(this.droits(), this.selectedDirectionIdFilter());

    this.ligneService.getByExercice(exerciceId, 0, 500, dirId).subscribe({
      next: data => {
        this.lignes.set(data.content);  // trimestres de chaque ligne fournis par le serveur
        this.selectedIds.set(new Set());
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  changerExercice(exercicePublicId: string): void {
    this.selectedExerciceId.set(exercicePublicId);
    this.selectedIds.set(new Set());
    const ex = this.exercices().find(e => e.publicId === exercicePublicId);
    if (ex) {
      this.saisieOuverte.set(ex.saisieOuverte !== false);
      this.trimestreService.getByAnnee(ex.annee).subscribe(tris => {
        // Trier par libellé pour assurer l'ordre T1, T2, T3, T4
        this.trimestres.set(tris.sort((a, b) => a.libelle.localeCompare(b.libelle)));
        // Par défaut, on sélectionne "Tous les trimestres" (chaîne vide)
        this.selectedTrimestreId.set('');
      });
    }
    this.loadLignes();
  }

  changerTrimestre(trimestrePublicId: string): void {
    this.selectedTrimestreId.set(trimestrePublicId);
    this.loadLignes();
  }

  changerDirection(directionPublicId: string): void {
    this.selectedDirectionIdFilter.set(directionPublicId);
    this.loadLignes();
  }

  setTab(tab: Tab): void {
    this.activeTab.set(tab);
    this.selectedIds.set(new Set());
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
      this.selectedIds.set(new Set(this.selectableRows().map(l => l.publicId!)));
    }
  }

  // ── Ouverture / fermeture des saisies (CDFM) ──────────────────────────────
  fermerSaisie(): void { this.basculerSaisie(false); }
  ouvrirSaisie(): void { this.basculerSaisie(true); }

  private basculerSaisie(ouvert: boolean): void {
    const exerciceId = this.selectedExerciceId();
    this.saisieLoading.set(true);
    this.exerciceService.toggleSaisie(exerciceId, ouvert).subscribe({
      next: () => {
        this.saisieOuverte.set(ouvert);
        this.exercices.update(list => list.map(e => e.publicId === exerciceId ? { ...e, saisieOuverte: ouvert } : e));
        this.saisieLoading.set(false);
      },
      error: () => { this.saisieLoading.set(false); }
    });
  }

  // ── Actions sur la sélection ──────────────────────────────────────────────
  /** Soumission par le directeur (D0 → D1) ou transmission à l'OD (D1 → D2). */
  soumettre(): void {
    this.executerAction(
      this.submitting,
      this.ligneService.bulkChangerStatut(Array.from(this.selectedVisibleIds()), this.submitTargetCode()),
      () => `${this.selectedCount()} ligne(s) soumise(s) avec succès.`,
      'Une erreur est survenue lors de la soumission.'
    );
  }

  /** Validation OD (D2 → D3A) ou adoption OP (D3A → D4A). */
  valider(): void {
    this.executerAction(
      this.validating,
      this.ligneService.bulkChangerStatut(Array.from(this.selectedVisibleIds()), this.nextValidCode()),
      () => `${this.selectedCount()} ligne(s) validée(s) avec succès.`,
      'Une erreur est survenue lors de la validation.'
    );
  }

  /** Rejet individuel et motivé de la ligne cochée ; faux s'il n'y a aucune ligne cochée. */
  rejeter(motif: string): boolean {
    const id = Array.from(this.selectedVisibleIds())[0];
    if (!id) return false;
    this.executerAction(
      this.rejecting,
      this.ligneService.changerStatut(id, this.rejectCode(), motif),
      () => 'Proposition rejetée avec succès.',
      'Une erreur est survenue lors du rejet.'
    );
    return true;
  }

  /** Suppression d'une ligne en saisie ; `apres` est appelé en cas de succès, avant le rechargement. */
  supprimer(ligne: LigneBudgetaireDTO, apres: () => void): void {
    if (!ligne.publicId) return;
    this.deleting.set(true);
    this.ligneService.delete(ligne.publicId).subscribe({
      next:  () => { this.deleting.set(false); apres(); this.loadLignes(); },
      error: () => { this.deleting.set(false); }
    });
  }

  afficherErreur(message: string): void {
    this.actionError.set(message);
  }

  afficherSucces(message: string): void {
    this.actionError.set(null);
    this.actionSuccess.set(message);
    this.programmerEffacementSucces();
  }

  /** Un seul minuteur pour le message de succès : un nouveau message annule l'effacement du précédent. */
  private minuteurSucces: ReturnType<typeof setTimeout> | null = null;

  private programmerEffacementSucces(): void {
    if (this.minuteurSucces !== null) clearTimeout(this.minuteurSucces);
    this.minuteurSucces = setTimeout(() => {
      this.actionSuccess.set(null);
      this.minuteurSucces = null;
    }, 5000);
  }

  /** Appel groupé au serveur : retour d'état, message, puis rechargement (sélection vidée seulement sur succès). */
  private executerAction(
    enCours: WritableSignal<boolean>,
    requete: Observable<void>,
    messageSucces: () => string,
    messageErreurParDefaut: string
  ): void {
    enCours.set(true);
    this.actionError.set(null);
    this.actionSuccess.set(null);

    requete.subscribe({
      next: () => {
        enCours.set(false);
        this.actionSuccess.set(messageSucces());
        this.selectedIds.set(new Set());
        this.loadLignes();
        // Auto-dismiss après 5s
        this.programmerEffacementSucces();
      },
      error: err => {
        enCours.set(false);
        this.actionError.set(err?.error?.message || messageErreurParDefaut);
      }
    });
  }
}
