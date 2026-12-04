import { Injectable, WritableSignal, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable, forkJoin, map, of } from 'rxjs';
import { AuthService } from '../../auth/services/auth.service';
import { ExerciceService } from '../../budget/services/exercice.service';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../budget/models/exercice.model';
import { CompteReserveDTO, OperationCompteDTO, TypeOperation } from '../models/compte-reserve.model';
import { CompteReserveService } from './compte-reserve.service';
import { LiquidationService } from './liquidation.service';
import {
  DroitsCompte, Tab, estModifiable, estSelectionnable, operationARejeter, selectionActive as regleSelectionActive,
  statutsEnAttente, statutsOnglet, totauxSelection
} from '../components/releve/releve-regles';

/**
 * État et actions de l'écran du relevé du compte (exercice, compte, onglet, page chargée, sélection).
 * Fourni par le composant de l'écran (providers) : il disparaît avec lui.
 * Les règles pures sont dans releve-regles.ts ; les fenêtres modales restent au composant.
 */
@Injectable()
export class ReleveEcranService {
  private readonly exerciceService = inject(ExerciceService);
  private readonly compteService = inject(CompteReserveService);
  private readonly authService = inject(AuthService);
  private readonly liquidationService = inject(LiquidationService);

  // ── Exercice, onglet et filtres (relevé validé par défaut) ────────────────
  readonly exercices = signal<ExerciceBudgetaireDTO[]>([]);
  readonly selectedExerciceId = signal('');
  readonly activeTab = signal<Tab>('VALIDATED');
  filtres = {
    dateDebut: '',
    dateFin:   '',
    type:      '' as TypeOperation | ''
  };

  // ── Relevé ────────────────────────────────────────────────────────────────
  readonly compte = signal<CompteReserveDTO | null>(null);
  readonly operations = signal<OperationCompteDTO[]>([]);
  readonly listLoading = signal(false);
  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly pendingCount = signal(0);
  /** Demandes d'autorisation de dépassement attendant la décision du TGE (liquidations C4T). */
  readonly depassementsEnAttente = signal(0);
  /** Total affiché sur l'onglet « Instances en attente » : opérations à traiter + dépassements. */
  readonly totalEnAttente = computed(() => this.pendingCount() + this.depassementsEnAttente());

  // ── Retour d'action (bandeau au-dessus du tableau) ────────────────────────
  readonly actionSuccess = signal<string | null>(null);
  readonly actionError = signal<string | null>(null);
  private successTimer?: ReturnType<typeof setTimeout>;

  // ── États des actions ─────────────────────────────────────────────────────
  readonly submitting = signal(false);
  readonly validating = signal(false);
  readonly rejecting = signal(false);

  // ── Droits ────────────────────────────────────────────────────────────────
  readonly canCreateOperation = computed(() => this.authService.hasPermission('compte:write'));
  readonly canSubmit = computed(() => this.authService.hasPermission('compte:submit'));
  readonly canValidate = computed(() => this.authService.hasPermission('compte:validate'));
  readonly canRead = computed(() => this.authService.hasPermission('compte:read'));
  readonly canAuthorizeOverdraft = computed(() => this.authService.hasPermission('compte:overdraft'));

  readonly droits = computed<DroitsCompte>(() => ({
    canCreate: this.canCreateOperation(), canSubmit: this.canSubmit(), canValidate: this.canValidate()
  }));

  readonly selectionActive = computed(() => regleSelectionActive(this.activeTab(), this.droits()));

  // ── Sélection ─────────────────────────────────────────────────────────────
  readonly selectedIds = signal<string[]>([]);
  readonly selectedIdSet = computed(() => new Set(this.selectedIds()));
  readonly selectableIds = computed(() => {
    const tab = this.activeTab();
    const droits = this.droits();
    return new Set(this.operations().filter(op => estSelectionnable(op, tab, droits)).map(op => op.publicId!));
  });
  readonly editableIds = computed(() => {
    const droits = this.droits();
    return new Set(this.operations().filter(op => estModifiable(op, droits)).map(op => op.publicId!));
  });
  readonly totauxSelection = computed(() => totauxSelection(this.operations(), this.selectedIdSet()));
  readonly operationToReject = computed(() => operationARejeter(this.operations(), this.selectedIds()));

  // ── Initialisation ────────────────────────────────────────────────────────
  /**
   * `onglet` : onglet demandé (lien du tableau de bord). Sinon, l'écran s'ouvre sur
   * « Instances en attente » quand quelque chose y attend l'utilisateur, et sur le relevé sinon.
   */
  init(onglet?: Tab): void {
    this.exerciceService.getAll(0, 50).subscribe(data => {
      this.exercices.set(data.content);
      const open = data.content.find(e => e.statut === ExerciceStatus.OUVERT);
      if (open?.publicId) this.selectedExerciceId.set(open.publicId);
      if (onglet) {
        this.activeTab.set(onglet);
        this.charger(0);
        return;
      }
      this.compterEnAttente().subscribe(total => {
        if (total > 0) this.activeTab.set('PENDING');
        this.charger(0);
      });
    });
  }

  /** Opérations en attente pour l'utilisateur + demandes de dépassement (TGE). */
  private compterEnAttente(): Observable<number> {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId) return of(0);
    const operations = regleSelectionActive('PENDING', this.droits())
      ? this.compteService.getHistorique(exerciceId, 0, 1, undefined, undefined, undefined, statutsEnAttente(this.droits()))
          .pipe(map(p => p.page.totalElements))
      : of(0);
    const depassements = this.canAuthorizeOverdraft()
      ? this.liquidationService.getDemandesDepassement(exerciceId).pipe(map(l => l.length))
      : of(0);
    return forkJoin([operations, depassements]).pipe(map(([a, b]) => a + b));
  }

  private chargerDepassementsEnAttente(): void {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId || !this.canAuthorizeOverdraft()) { this.depassementsEnAttente.set(0); return; }
    this.liquidationService.getDemandesDepassement(exerciceId).subscribe({
      next: l => this.depassementsEnAttente.set(l.length),
      error: () => this.depassementsEnAttente.set(0),
    });
  }

  // ── Chargement, onglets et filtres ────────────────────────────────────────
  charger(page: number = 0): void {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId) return;
    this.listLoading.set(true);
    this.selectedIds.set([]);

    this.compteService.getCompte(exerciceId).subscribe(c => this.compte.set(c));
    this.chargerDepassementsEnAttente();
    this.compteService.getHistorique(
      exerciceId, page, 20,
      this.filtres.dateDebut || undefined,
      this.filtres.dateFin   || undefined,
      this.filtres.type      || undefined,
      statutsOnglet(this.activeTab(), this.droits())
    ).subscribe({
      next: data => {
        this.operations.set(data.content);
        this.currentPage.set(data.page.number);
        this.totalPages.set(data.page.totalPages);
        this.listLoading.set(false);

        // Sur l'onglet « en attente », le total est le nombre d'opérations en attente
        if (this.activeTab() === 'PENDING') {
          this.pendingCount.set(data.page.totalElements);
        } else {
          this.chargerNombreEnAttente();
        }
      },
      error: () => this.listLoading.set(false)
    });
  }

  private chargerNombreEnAttente(): void {
    const exerciceId = this.selectedExerciceId();
    if (!exerciceId) return;
    this.compteService.getHistorique(
      exerciceId, 0, 1, undefined, undefined, undefined, statutsEnAttente(this.droits())
    ).subscribe({
      next: data => this.pendingCount.set(data.page.totalElements)
    });
  }

  changerExercice(exercicePublicId: string): void {
    this.selectedExerciceId.set(exercicePublicId);
    this.reinitialiserFiltres();
  }

  reinitialiserFiltres(): void {
    this.filtres = { dateDebut: '', dateFin: '', type: '' };
    this.charger(0);
  }

  changerOnglet(tab: Tab): void {
    this.activeTab.set(tab);
    this.reinitialiserFiltres();
  }

  // ── Sélection ─────────────────────────────────────────────────────────────
  toggleSelect(id: string): void {
    const current = this.selectedIds();
    this.selectedIds.set(current.includes(id) ? current.filter(i => i !== id) : [...current, id]);
  }

  /** Coche ou décoche toutes les opérations cochables (et seulement elles). */
  toggleSelectAll(): void {
    const selectable = [...this.selectableIds()];
    const all = selectable.length > 0 && selectable.every(id => this.selectedIdSet().has(id));
    this.selectedIds.set(all ? [] : selectable);
  }

  // ── Actions du circuit ────────────────────────────────────────────────────
  /**
   * Soumission de la sélection, après confirmation ; `apres` est appelé dans tous les cas.
   * Ignorée pendant un envoi en cours (pas de double soumission sur un double clic).
   */
  soumettre(apres: () => void): void {
    const ids = this.selectedIds();
    if (ids.length === 0 || this.submitting()) return;
    this.executerAction(
      this.submitting,
      this.compteService.soumettreOperations(ids),
      () => this.notifierSucces(`${ids.length} opération(s) soumise(s) au TGE avec succès.`),
      'Erreur lors de la soumission.',
      apres
    );
  }

  /** `apres` est appelé dans tous les cas (succès ou erreur), pour fermer la fenêtre de confirmation. */
  valider(apres: () => void): void {
    const ids = this.selectedIds();
    if (ids.length === 0) return;
    this.executerAction(
      this.validating,
      this.compteService.validerOperations(ids),
      () => this.notifierSucces(`${ids.length} opération(s) validée(s) — solde du compte mis à jour.`),
      'Erreur lors de la validation.',
      apres
    );
  }

  /** Rejet individuel et motivé ; `apres` est appelé dans tous les cas (succès ou erreur). */
  rejeter(motif: string, apres: () => void): void {
    const ids = this.selectedIds();
    if (ids.length !== 1) return;
    this.executerAction(
      this.rejecting,
      this.compteService.rejeterOperations(ids, motif),
      () => this.notifierSucces('Opération rejetée avec succès.'),
      'Erreur lors du rejet.',
      apres
    );
  }

  /** Suppression d'un brouillon ; `apres` est appelé dans tous les cas (succès ou erreur). */
  supprimer(id: string, apres: () => void): void {
    this.compteService.supprimerOperation(id).subscribe({
      next: () => {
        apres();
        this.notifierSucces('Opération supprimée.');
        this.charger(0);
      },
      error: err => {
        apres();
        this.notifierErreur(err, 'Erreur lors de la suppression.');
      }
    });
  }

  notifierSucces(message: string): void {
    this.actionError.set(null);
    this.actionSuccess.set(message);
    clearTimeout(this.successTimer);
    this.successTimer = setTimeout(() => this.actionSuccess.set(null), 5000);
  }

  private notifierErreur(err: HttpErrorResponse, messageParDefaut: string): void {
    this.actionSuccess.set(null);
    this.actionError.set(err?.error?.message || messageParDefaut);
  }

  /** Appel au serveur sur la sélection : retour d'état, fermeture de la fenêtre, message, puis rechargement. */
  private executerAction<T>(
    enCours: WritableSignal<boolean>,
    requete: Observable<T>,
    surSucces: () => void,
    messageErreurParDefaut: string,
    apres: () => void
  ): void {
    enCours.set(true);
    requete.subscribe({
      next: () => {
        enCours.set(false);
        apres();
        this.selectedIds.set([]);
        surSucces();
        this.charger(0);
      },
      error: err => {
        enCours.set(false);
        apres();
        this.notifierErreur(err, messageErreurParDefaut);
      }
    });
  }
}
