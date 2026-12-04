import { Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LiquidationDTO } from '../../../models/liquidation.model';
import { formatAmount, statutBadgeClass } from '../../../utils/liquidation-format';
import { Tab } from '../liquidation-regles';
import { StatutLibellePipe } from '../../../../shared/pipes/statut-libelle.pipe';

/**
 * Tableau des liquidations : affichage, cases à cocher, actions de ligne et pagination (côté serveur).
 * Ne décide de rien : la page fournit les lignes et ce qui est cochable / modifiable, et reçoit les clics.
 */
@Component({
  selector: 'app-liquidations-table',
  standalone: true,
  imports: [CommonModule, StatutLibellePipe],
  templateUrl: './liquidations-table.html',
  styleUrl: './liquidations-table.scss'
})
export class LiquidationsTableComponent {
  liquidations = input.required<LiquidationDTO[]>();
  loading = input(false);
  tab = input<Tab>('PENDING');
  /** Une recherche est saisie : le message de liste vide le dit. */
  rechercheActive = input(false);
  /** Colonne des cases à cocher (onglet « en attente », profils du circuit). */
  selectionActive = input(false);
  selectableIds = input<ReadonlySet<string>>(new Set());
  selectedIds = input<ReadonlySet<string>>(new Set());
  editableIds = input<ReadonlySet<string>>(new Set());
  /** Ordonnateurs : le total porte sur la sélection quand elle n'est pas vide. */
  totalSurSelection = input(false);
  /** Pagination serveur (page commençant à 0). */
  page = input(0);
  totalPages = input(0);

  toggleSelect = output<string>();
  toggleSelectAll = output<void>();
  detail = output<LiquidationDTO>();
  edit = output<LiquidationDTO>();
  remove = output<LiquidationDTO>();
  pageChange = output<number>();

  allSelected = computed(() => {
    const selectable = this.selectableIds();
    return selectable.size > 0 && [...selectable].every(id => this.selectedIds().has(id));
  });
  someSelected = computed(() => this.selectedIds().size > 0 && !this.allSelected());

  showSelectionTotal = computed(() => this.totalSurSelection() && this.selectedIds().size > 0);
  total = computed(() => this.liquidations()
    .filter(l => !this.showSelectionTotal() || this.selectedIds().has(l.publicId!))
    .reduce((s, l) => s + (l.montant || 0), 0));

  /** Colonnes avant « Montant » : (case) + Date, Ligne, Direction, T, Prestataire, Références. */
  labelColspan = computed(() => this.selectionActive() ? 7 : 6);
  colCount = computed(() => this.labelColspan() + 3);

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;

  isSelectable(l: LiquidationDTO): boolean { return this.selectableIds().has(l.publicId!); }
  isSelected(l: LiquidationDTO): boolean { return this.selectedIds().has(l.publicId!); }
  isEditable(l: LiquidationDTO): boolean { return this.editableIds().has(l.publicId!); }

  onRowClick(l: LiquidationDTO): void {
    if (this.isSelectable(l)) this.toggleSelect.emit(l.publicId!);
  }
}
