import { Injectable, inject, signal } from '@angular/core';
import { FormBuilder, FormControl } from '@angular/forms';
import { Observable, Subscription } from 'rxjs';
import { Page } from '../../shared/models/pagination.model';
import { AuditLogDTO } from '../models/audit-log.model';
import { AuditLogService } from './audit-log.service';
import { AuditFormValue, toAuditFilters } from '../utils/audit-filtres';
import { auditCsvFilename, buildAuditCsv } from '../utils/audit-export';
import { criteresImpression, etendueImpression, logsAImprimer } from '../utils/audit-print';
import { downloadTextFile } from '../../shared/utils/download';

/** État et actions de l'écran du journal d'audit : filtres, pagination, impression, export CSV. */
@Injectable()
export class AuditEcranService {
  private readonly fb = inject(FormBuilder);
  private readonly auditService = inject(AuditLogService);

  loading = signal(false);
  logs    = signal<AuditLogDTO[]>([]);

  currentPage   = signal(0);
  totalElements = signal(0);
  totalPages    = signal(0);

  pageSizeControl = new FormControl(20);

  auditForm = this.fb.group({
    dateDebut: [''],
    dateFin: [''],
    status: [''],
    entityType: [''],
    action: [''],
    username: [''],
  });

  showPrintModal  = signal(false);
  printAllLoading = signal(false);
  printLogs       = signal<AuditLogDTO[]>([]);  // vide = page courante

  exportCsvLoading = signal(false);

  // Chargement en cours : annulé par le suivant, pour qu'une réponse en retard n'écrase pas un filtre plus récent
  private chargement?: Subscription;

  load(): void {
    this.loading.set(true);
    const pageSize = this.pageSizeControl.value || 20;

    this.chargement?.unsubscribe();
    this.chargement = this.auditService.getAll(toAuditFilters(this.filtres(), this.currentPage(), pageSize)).subscribe({
      next: data => {
        this.logs.set(data.content);
        this.currentPage.set(data.page.number);
        this.totalElements.set(data.page.totalElements);
        this.totalPages.set(data.page.totalPages);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  appliquerFiltres(): void {
    if (this.auditForm.invalid) return;
    this.currentPage.set(0);
    this.load();
  }

  reinitialiser(): void {
    this.auditForm.reset({
      dateDebut: '', dateFin: '', status: '', entityType: '', action: '', username: ''
    });
    this.currentPage.set(0);
    this.load();
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages()) return;
    this.currentPage.set(page);
    this.load();
  }

  onPageSizeChange(): void {
    this.currentPage.set(0);
    this.load();
  }

  pages(): number[] {
    const total = this.totalPages();
    const cur   = this.currentPage();
    const start = Math.max(0, cur - 2);
    const end   = Math.min(total - 1, cur + 2);
    return Array.from({ length: end - start + 1 }, (_, i) => start + i);
  }

  // ── Impression ─────────────────────────────────────────────────────────────
  printReport(): void {
    this.showPrintModal.set(true);
  }

  closePrintModal(): void {
    this.showPrintModal.set(false);
  }

  doPrintCurrentPage(): void {
    this.printLogs.set([]);
    this.showPrintModal.set(false);
    setTimeout(() => window.print(), 50);
  }

  doPrintAllPages(): void {
    this.printAllLoading.set(true);
    this.chargerTout().subscribe({
      next: data => {
        this.printLogs.set(data.content);
        this.printAllLoading.set(false);
        this.showPrintModal.set(false);
        setTimeout(() => {
          window.print();
          this.printLogs.set([]);
        }, 100);
      },
      error: () => {
        this.printAllLoading.set(false);
        this.showPrintModal.set(false);
      },
    });
  }

  logsForPrint(): AuditLogDTO[] {
    return logsAImprimer(this.printLogs(), this.logs());
  }

  /** « Entrées a à b sur N » ou « Rapport complet : N entrée(s) », en tête du rapport imprimé. */
  etendueImpression(): string {
    return etendueImpression(this.printLogs().length, this.logs().length,
      this.currentPage(), this.pageSizeControl.value || 20, this.totalElements());
  }

  criteresImpression(): string {
    return criteresImpression(this.filtres());
  }

  // ── Export CSV ─────────────────────────────────────────────────────────────
  exportCsv(): void {
    this.exportCsvLoading.set(true);
    this.chargerTout().subscribe({
      next: data => {
        this.exportCsvLoading.set(false);
        downloadTextFile(buildAuditCsv(data.content), auditCsvFilename(), 'text/csv;charset=utf-8;');
      },
      error: () => this.exportCsvLoading.set(false),
    });
  }

  private filtres(): AuditFormValue {
    return this.auditForm.value as AuditFormValue;
  }

  /** Toutes les entrées correspondant aux filtres, en une seule page. */
  private chargerTout(): Observable<Page<AuditLogDTO>> {
    return this.auditService.getAll(toAuditFilters(this.filtres(), 0, this.totalElements() || 10000));
  }
}
