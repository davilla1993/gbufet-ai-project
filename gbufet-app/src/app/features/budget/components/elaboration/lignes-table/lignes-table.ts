import { Component, computed, input, linkedSignal, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LigneBudgetaireDTO } from '../../../models/ligne-budgetaire.model';
import { formatAmount, reportTags, statutBadgeClass } from '../../../utils/budget-format';
import { StatutLibellePipe } from '../../../../shared/pipes/statut-libelle.pipe';

const PAGE_SIZE = 20;

/**
 * Tableau paginé des lignes budgétaires : affichage, cases à cocher et actions de ligne.
 * Ne décide de rien : la page fournit les lignes et ce qui est cochable / modifiable,
 * et reçoit les clics. La barre d'outils (recherche, impression) est projetée par la page.
 */
@Component({
  selector: 'app-lignes-table',
  standalone: true,
  imports: [CommonModule, StatutLibellePipe],
  templateUrl: './lignes-table.html',
  styleUrl: './lignes-table.scss'
})
export class LignesTableComponent {
  lignes = input.required<LigneBudgetaireDTO[]>();
  loading = input(false);
  /** Colonne des cases à cocher (onglet « en attente », profils du circuit). */
  selectionActive = input(false);
  selectableIds = input<ReadonlySet<string>>(new Set());
  selectedIds = input<ReadonlySet<string>>(new Set());
  editableIds = input<ReadonlySet<string>>(new Set());
  /** Lignes rejetées corrigeables : bouton « Corriger », clic sur la ligne. */
  corrigeableIds = input<ReadonlySet<string>>(new Set());
  /** Signale les lignes en saisie au montant suspect (≤ 100 FCFA). */
  signalerPetitsMontants = input(false);
  /** Bouton « Historique » sur chaque ligne (permission ligne:historique). */
  historiqueVisible = input(false);

  toggleSelect = output<string>();
  toggleSelectAll = output<void>();
  detail = output<LigneBudgetaireDTO>();
  edit = output<LigneBudgetaireDTO>();
  remove = output<LigneBudgetaireDTO>();
  historique = output<LigneBudgetaireDTO>();
  corriger = output<LigneBudgetaireDTO>();

  /** Revient à la page 1 dès que les lignes affichées changent (recherche, onglet, rechargement). */
  currentPage = linkedSignal({ source: this.lignes, computation: () => 1 });
  totalPages = computed(() => Math.max(1, Math.ceil(this.lignes().length / PAGE_SIZE)));
  pageLignes = computed(() => {
    const start = (this.currentPage() - 1) * PAGE_SIZE;
    return this.lignes().slice(start, start + PAGE_SIZE);
  });

  totals = computed(() => {
    const previsionnel = this.lignes().reduce((s, l) => s + (l.montantPrevisionnel || 0), 0);
    const execute = this.lignes().reduce((s, l) => s + (l.montantExecute || 0), 0);
    return { previsionnel, execute, disponible: previsionnel - execute };
  });

  allSelected = computed(() => {
    const selectable = this.selectableIds();
    return selectable.size > 0 && [...selectable].every(id => this.selectedIds().has(id));
  });
  someSelected = computed(() => this.selectedIds().size > 0 && !this.allSelected());

  /** Colonnes avant « Prévisionnel » : (case) + Code, Libellé, Direction, Trimestre. */
  labelColspan = computed(() => this.selectionActive() ? 5 : 4);
  colCount = computed(() => this.labelColspan() + 5);

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;
  readonly reportTags = reportTags;

  isSelectable(l: LigneBudgetaireDTO): boolean { return this.selectableIds().has(l.publicId!); }
  isSelected(l: LigneBudgetaireDTO): boolean { return this.selectedIds().has(l.publicId!); }
  isEditable(l: LigneBudgetaireDTO): boolean { return this.editableIds().has(l.publicId!); }
  isCorrigeable(l: LigneBudgetaireDTO): boolean { return this.corrigeableIds().has(l.publicId!); }

  petitMontant(l: LigneBudgetaireDTO): boolean {
    const m = l.montantPrevisionnel || 0;
    return this.signalerPetitsMontants() && m > 0 && m <= 100 && l.statut.code === 'D1';
  }

  onRowClick(l: LigneBudgetaireDTO): void {
    if (this.isSelectable(l)) this.toggleSelect.emit(l.publicId!);
    else if (this.isCorrigeable(l)) this.corriger.emit(l);
  }

  prevPage(): void { if (this.currentPage() > 1) this.currentPage.update(p => p - 1); }
  nextPage(): void { if (this.currentPage() < this.totalPages()) this.currentPage.update(p => p + 1); }
}
