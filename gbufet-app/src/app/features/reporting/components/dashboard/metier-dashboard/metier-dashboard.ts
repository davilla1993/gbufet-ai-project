import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin, Observable, of } from 'rxjs';
import { AuthService } from '../../../../auth/services/auth.service';
import { LigneBudgetaireService } from '../../../../budget/services/ligne-budgetaire.service';
import { CompteReserveService } from '../../../../execution/services/compte-reserve.service';
import { LiquidationService } from '../../../../execution/services/liquidation.service';
import { LigneBudgetaireDTO } from '../../../../budget/models/ligne-budgetaire.model';
import { CompteReserveDTO, OperationCompteDTO, estDepassementAutorise } from '../../../../execution/models/compte-reserve.model';
import { LiquidationDTO } from '../../../../execution/models/liquidation.model';
import { fmt, liqBadgeClass, tauxColor, tauxExec } from '../../../utils/dashboard-format';

/** Imputation (code × direction) cumulée sur ses trimestres, pour le Top 5. */
interface TopLigne {
  cle: string;
  code: string;
  libelle: string;
  direction: string;
  previsionnel: number;
  execute: number;
}

/**
 * Tableau de bord métier (profils budgétaires) : exécution du budget adopté, lignes les plus
 * consommées, dernières liquidations et opérations du compte, selon les droits de l'utilisateur.
 * Vue « direction » : uniquement les lignes de la direction de l'utilisateur.
 */
@Component({
  selector: 'app-metier-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './metier-dashboard.html',
  styleUrl: './metier-dashboard.scss'
})
export class MetierDashboardComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly ligneService = inject(LigneBudgetaireService);
  private readonly compteService = inject(CompteReserveService);
  private readonly liquidationService = inject(LiquidationService);

  exercicePublicId = input.required<string>();
  exerciceAnnee = input(0);
  /** Vue limitée à la direction de l'utilisateur. */
  vueDirection = input(false);

  loading = signal(true);
  lignes       = signal<LigneBudgetaireDTO[]>([]);
  compte       = signal<CompteReserveDTO | null>(null);
  liquidations = signal<LiquidationDTO[]>([]);
  operations   = signal<OperationCompteDTO[]>([]);

  isUserDirection    = computed(() => this.vueDirection());
  canSeeCompteDetail = computed(() => this.authService.hasPermission('dashboard:compte'));
  // Une carte n'existe que si la permission qui l'alimente est accordée : sinon elle afficherait
  // « 0 » ou « aucune » pour une donnée qui n'a simplement pas été chargée.
  canSeeCompte       = computed(() => !this.vueDirection() && this.authService.hasPermission('compte:read'));
  canSeeLiquidations = computed(() => !this.vueDirection() && this.authService.hasPermission('liquidation:read'));

  lignesD4A = computed(() => this.lignes().filter(l => l.statut.code === 'D4A'));
  totalPrevisionnel = computed(() => this.lignesD4A().reduce((s, l) => s + (l.montantPrevisionnel || 0), 0));
  totalExecute      = computed(() => this.lignesD4A().reduce((s, l) => s + (l.montantExecute || 0), 0));
  tauxGlobal        = computed(() => tauxExec(this.totalExecute(), this.totalPrevisionnel()));
  totalDisponible   = computed(() => this.totalPrevisionnel() - this.totalExecute());

  /**
   * Top 5 des imputations les plus consommées. Une ligne budgétaire existe par trimestre :
   * on cumule donc par imputation et direction, et on ne garde que ce qui a été exécuté
   * (un classement de lignes à 0 % n'apprend rien).
   */
  topLignes = computed(() => {
    const parImputation = new Map<string, TopLigne>();
    for (const l of this.lignesD4A()) {
      const cle = `${l.nomenclature.code}|${l.direction.code}`;
      const t = parImputation.get(cle) ?? {
        cle, code: l.nomenclature.code, libelle: l.nomenclature.libelle,
        direction: l.direction.code, previsionnel: 0, execute: 0,
      };
      t.previsionnel += l.montantPrevisionnel || 0;
      t.execute      += l.montantExecute || 0;
      parImputation.set(cle, t);
    }
    return [...parImputation.values()]
      .filter(t => t.previsionnel > 0 && t.execute > 0)
      .sort((a, b) => b.execute / b.previsionnel - a.execute / a.previsionnel || b.execute - a.execute)
      .slice(0, 5);
  });

  // Répartition trimestrielle des lignes adoptées : dotation (prévisionnel) et exécuté par trimestre.
  // Une ligne porte en pratique un seul trimestre ; si elle en avait plusieurs, ses montants
  // seraient répartis à parts égales (pas de double comptage).
  readonly CHART_H = 130;
  quarterBars = computed(() => {
    const dots = [0, 0, 0, 0];
    const exs  = [0, 0, 0, 0];
    for (const l of this.lignesD4A()) {
      // Libellés « T1 » … « T4 » → index 0..3
      const quarters = l.trimestres
        .map(t => Number(/T(\d)/.exec(t.libelle)?.[1]) - 1)
        .filter(i => i >= 0 && i < 4);
      if (quarters.length === 0) continue;
      for (const i of quarters) {
        dots[i] += (l.montantPrevisionnel || 0) / quarters.length;
        exs[i]  += (l.montantExecute || 0) / quarters.length;
      }
    }
    const max  = Math.max(...dots, ...exs, 1);
    return [0, 1, 2, 3].map(i => ({
      label: `T${i + 1}`,
      dot: dots[i], ex: exs[i],
      dotH: Math.round((dots[i] / max) * this.CHART_H),
      exH:  Math.round((exs[i]  / max) * this.CHART_H),
      taux: dots[i] > 0 ? Math.min(100, Math.round((exs[i] / dots[i]) * 100)) : 0,
    }));
  });

  readonly DONUT_R = 45;
  readonly DONUT_C = +(2 * Math.PI * 45).toFixed(2);
  donutSegments = computed(() => {
    const prev  = this.totalPrevisionnel() || 1;
    const exec  = this.totalExecute();
    const dispo = Math.max(0, prev - exec);
    const items = [
      { label: 'Exécuté',    amount: exec,  color: '#16a34a' },
      { label: 'Disponible', amount: dispo, color: '#0A4275' },
    ];
    let offset = 0;
    return items.map(d => {
      const dash = (d.amount / prev) * this.DONUT_C;
      const pct  = Math.round((d.amount / prev) * 100);
      const seg  = { ...d, dash, offset, pct };
      offset += dash;
      return seg;
    });
  });

  readonly fmt = fmt;
  readonly fmtShort = fmt;
  readonly tauxColor = tauxColor;
  readonly tauxExec = tauxExec;
  readonly liqBadgeClass = liqBadgeClass;
  readonly estDepassementAutorise = estDepassementAutorise;

  ngOnInit(): void {
    const exId = this.exercicePublicId();
    const can = (p: string) => this.authService.hasPermission(p);

    if (this.vueDirection()) {
      if (!can('ligne:read')) { this.loading.set(false); return; }
      const dirId = this.authService.currentUser()?.directionPublicId;
      this.ligneService.getByExercice(exId, 0, 500, dirId).subscribe({
        next: r => { this.lignes.set(r.content); this.loading.set(false); },
        error: () => this.loading.set(false),
      });
      return;
    }

    // Seules les données que l'utilisateur a le droit de lire sont demandées ; les autres valent null.
    const siAutorise = <T>(permission: string, appel: () => Observable<T>): Observable<T | null> =>
      can(permission) ? appel() : of(null);
    forkJoin({
      lignes:       siAutorise('ligne:read', () => this.ligneService.getByExercice(exId, 0, 500)),
      compte:       siAutorise('compte:read', () => this.compteService.getCompte(exId)),
      operations:   siAutorise('dashboard:compte', () => this.compteService.getHistorique(exId, 0, 5)),
      liquidations: siAutorise('liquidation:read', () => this.liquidationService.getAll(0, 5, exId)),
    }).subscribe({
      next: r => {
        if (r.lignes) this.lignes.set(r.lignes.content);
        if (r.compte) this.compte.set(r.compte);
        if (r.liquidations) this.liquidations.set(r.liquidations.content);
        if (r.operations) this.operations.set(r.operations.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
