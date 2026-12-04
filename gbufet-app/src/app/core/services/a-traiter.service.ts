import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, shareReplay, switchMap } from 'rxjs';
import { AuthService } from '../../features/auth/services/auth.service';
import { ExerciceService } from '../../features/budget/services/exercice.service';
import { ExerciceStatus } from '../../features/budget/models/exercice.model';
import { LigneBudgetaireService } from '../../features/budget/services/ligne-budgetaire.service';
import { LiquidationService } from '../../features/execution/services/liquidation.service';
import { CompteReserveService } from '../../features/execution/services/compte-reserve.service';
import { AmenagementService } from '../../features/execution/services/amenagement.service';
import { ClotureService } from '../../features/cloture/services/cloture.service';
import { EtatClotureDTO } from '../../features/cloture/models/cloture.model';

/** Une catégorie de dossiers qui attendent l'utilisateur, avec l'écran où les traiter. */
export interface ElementATraiter {
  libelle: string;
  nombre: number;
  lien: string;
  queryParams?: Record<string, string>;
}

interface Regle {
  permission: string;
  /** [singulier, pluriel] : accordé au nombre. */
  libelle: [string, string];
  lien: string;
  queryParams?: Record<string, string>;
  compter: (exerciceId: string, lignes: () => Observable<Record<string, number>>) => Observable<number>;
}

/**
 * « À traiter » (cloche de l'en-tête) : ce qui attend une action du profil actif, sur l'exercice
 * ouvert. Aucune table de notifications : les nombres viennent des listes déjà exposées par
 * l'API, selon les permissions du profil actif. Recalculé à chaque navigation et à
 * l'ouverture du panneau.
 */
@Injectable({ providedIn: 'root' })
export class ATraiterService {
  private readonly auth = inject(AuthService);
  private readonly exercices = inject(ExerciceService);
  private readonly lignes = inject(LigneBudgetaireService);
  private readonly liquidations = inject(LiquidationService);
  private readonly compte = inject(CompteReserveService);
  private readonly amenagements = inject(AmenagementService);
  private readonly clotures = inject(ClotureService);

  readonly elements = signal<ElementATraiter[]>([]);
  readonly total = computed(() => this.elements().reduce((s, e) => s + e.nombre, 0));

  private readonly regles: Regle[] = [
    // Élaboration budgétaire
    { permission: 'budget:submit', libelle: ['Brouillon de ligne à soumettre', 'Brouillons de lignes à soumettre'], lien: '/budget/lignes',
      compter: (_, l) => l().pipe(map(c => c['D0'] ?? 0)) },
    { permission: 'budget:transmit', libelle: ["Ligne à soumettre à l'OD", "Lignes à soumettre à l'OD"], lien: '/budget/lignes',
      compter: (_, l) => l().pipe(map(c => c['D1'] ?? 0)) },
    { permission: 'budget:validate', libelle: ['Ligne budgétaire en attente de votre approbation', 'Lignes budgétaires en attente de votre approbation'], lien: '/budget/lignes',
      compter: (_, l) => l().pipe(map(c => c['D2'] ?? 0)) },
    { permission: 'budget:adopt', libelle: ['Ligne budgétaire en attente de votre adoption', 'Lignes budgétaires en attente de votre adoption'], lien: '/budget/lignes',
      compter: (_, l) => l().pipe(map(c => c['D3A'] ?? 0)) },
    // Liquidations
    { permission: 'liquidation:submit', libelle: ["Liquidation à soumettre à l'OD", "Liquidations à soumettre à l'OD"], lien: '/execution/liquidation',
      compter: ex => this.liquidations.getAll(0, 1, ex, 'C1').pipe(map(p => p.page.totalElements)) },
    { permission: 'liquidation:validate', libelle: ['Liquidation en attente de votre approbation', 'Liquidations en attente de votre approbation'], lien: '/execution/liquidation',
      compter: ex => this.liquidations.getAll(0, 1, ex, 'C2').pipe(map(p => p.page.totalElements)) },
    { permission: 'liquidation:approve', libelle: ['Liquidation en attente de votre approbation', 'Liquidations en attente de votre approbation'], lien: '/execution/liquidation',
      compter: ex => this.liquidations.getAll(0, 1, ex, 'C3A').pipe(map(p => p.page.totalElements)) },
    // Aménagements (validés par l'OD)
    { permission: 'amenagement:validate', libelle: ["Demande d'aménagement en attente de votre approbation", "Demandes d'aménagement en attente de votre approbation"], lien: '/execution/amenagement',
      compter: ex => this.amenagements.getAll(ex, undefined, 'EN_ATTENTE_OD', 0, 1).pipe(map(p => p.page.totalElements)) },
    // Compte Fonds d'Équipement
    { permission: 'compte:submit', libelle: ['Opération du compte à soumettre', 'Opérations du compte à soumettre'], lien: '/compte/releve', queryParams: { onglet: 'PENDING' },
      compter: ex => this.compte.getHistorique(ex, 0, 1, undefined, undefined, undefined, 'FR1').pipe(map(p => p.page.totalElements)) },
    { permission: 'compte:validate', libelle: ['Opération en attente de votre approbation', 'Opérations en attente de votre approbation'], lien: '/compte/releve', queryParams: { onglet: 'PENDING' },
      compter: ex => this.compte.getHistorique(ex, 0, 1, undefined, undefined, undefined, 'FR2').pipe(map(p => p.page.totalElements)) },
    { permission: 'compte:overdraft', libelle: ['Dépassement en attente de votre approbation', 'Dépassements en attente de votre approbation'], lien: '/compte/releve', queryParams: { onglet: 'PENDING' },
      compter: ex => this.liquidations.getDemandesDepassement(ex).pipe(map(l => l.length)) },
    // Clôtures : l'OD est prévenu quand les visas sont posés et que plus rien n'est en cours
    { permission: 'trimestre:write', libelle: ['Trimestre visé, prêt à être clôturé', 'Trimestres visés, prêts à être clôturés'], lien: '/clotures',
      compter: ex => this.etatCloture(ex).pipe(map(e => e.trimestres.filter(t => t.statut === 'OUVERT' && t.blocages.length === 0).length)) },
    { permission: 'exercice:display', libelle: ['Exercice visé, prêt à être clôturé', 'Exercices visés, prêts à être clôturés'], lien: '/clotures',
      compter: ex => this.etatCloture(ex).pipe(map(e => e.statut === ExerciceStatus.OUVERT && e.blocages.length === 0 ? 1 : 0)) },
  ];

  /** État des clôtures, demandé une seule fois par rafraîchissement pour les deux règles de l'OD. */
  private etatCloture$: Observable<EtatClotureDTO> | null = null;
  private etatCloture(exerciceId: string): Observable<EtatClotureDTO> {
    return this.etatCloture$ ??= this.clotures.getEtat(exerciceId).pipe(shareReplay(1));
  }

  rafraichir(): void {
    this.etatCloture$ = null;
    if (!this.auth.currentUser()) { this.elements.set([]); return; }
    const applicables = this.regles.filter(r => this.auth.hasPermission(r.permission));
    if (applicables.length === 0) { this.elements.set([]); return; }

    this.exercices.getAll(0, 50).pipe(
      map(p => p.content.find(e => e.statut === ExerciceStatus.OUVERT)?.publicId),
      switchMap(exId => {
        if (!exId) return of([] as ElementATraiter[]);
        // Les lignes ne sont chargées qu'une fois, même si plusieurs règles en ont besoin
        let parStatut$: Observable<Record<string, number>> | null = null;
        const lignesParStatut = () => parStatut$ ??= this.lignes.getByExercice(exId, 0, 500).pipe(
          map(p => p.content.reduce<Record<string, number>>((acc, l) => {
            acc[l.statut.code] = (acc[l.statut.code] ?? 0) + 1;
            return acc;
          }, {})),
          shareReplay(1),
        );
        return forkJoin(applicables.map(r => r.compter(exId, lignesParStatut).pipe(
          catchError(() => of(0)),
          map(nombre => ({ libelle: nombre > 1 ? r.libelle[1] : r.libelle[0], nombre, lien: r.lien, queryParams: r.queryParams })),
        )));
      }),
      catchError(() => of([] as ElementATraiter[])),
    ).subscribe(liste => this.elements.set(liste.filter(e => e.nombre > 0)));
  }
}
