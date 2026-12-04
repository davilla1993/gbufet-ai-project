import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import { AuditLogService } from '../../../../supervision/services/audit-log.service';
import { AuditLogDTO, AuditStatsDTO } from '../../../../supervision/models/audit-log.model';
import { auditActionIcon } from '../../../utils/dashboard-format';
import { actionLabel, entityLabel } from '../../../../supervision/utils/audit-format';

/**
 * Tableau de bord de l'auditeur : synthèse de tout le journal (calculée par le serveur)
 * et dernières actions.
 */
@Component({
  selector: 'app-auditor-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './auditor-dashboard.html',
  styleUrl: './auditor-dashboard.scss'
})
export class AuditorDashboardComponent implements OnInit {
  readonly actionLabel = actionLabel;
  readonly entityLabel = entityLabel;
  private readonly auditLogService = inject(AuditLogService);

  loading = signal(true);
  /** Dernières actions affichées dans la liste. */
  auditLogs = signal<AuditLogDTO[]>([]);
  stats     = signal<AuditStatsDTO | null>(null);

  auditTotalActions = computed(() => this.stats()?.total ?? 0);
  auditSuccessCount = computed(() => this.stats()?.reussies ?? 0);
  auditFailedCount  = computed(() => this.stats()?.echecs ?? 0);
  /** Nombre de types d'entités apparaissant dans le journal. */
  auditEntityTypes  = computed(() => this.stats()?.parEntite.length ?? 0);

  auditByAction = computed(() =>
    (this.stats()?.parAction ?? []).slice(0, 6).map(c => ({ action: c.cle, count: c.nombre })));
  auditByEntity = computed(() =>
    (this.stats()?.parEntite ?? []).slice(0, 5).map(c => ({ entity: c.cle, count: c.nombre })));

  readonly auditActionIcon = auditActionIcon;

  ngOnInit(): void {
    forkJoin({
      stats:   this.auditLogService.getStats(),
      recents: this.auditLogService.getAll({ page: 0, size: 8 }),
    }).subscribe({
      next: r => {
        this.stats.set(r.stats);
        this.auditLogs.set(r.recents.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
