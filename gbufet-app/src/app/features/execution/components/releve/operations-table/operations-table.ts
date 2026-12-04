import { Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { OperationCompteDTO, estDepassementAutorise } from '../../../models/compte-reserve.model';
import { formatAmount } from '../../../../shared/utils/amount';
import { statutBadgeClass } from '../../../../shared/utils/statut-badge';
import { Tab } from '../releve-regles';

/**
 * Tableau des opérations du compte : affichage, cases à cocher, actions sur les brouillons,
 * pagination (côté serveur). La page fournit ce qui est cochable / modifiable et reçoit les clics.
 */
@Component({
  selector: 'app-operations-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './operations-table.html',
  styleUrl: './operations-table.scss'
})
export class OperationsTableComponent {
  operations = input.required<OperationCompteDTO[]>();
  loading = input(false);
  /** Aucun exercice choisi : message d'invitation au lieu de la liste. */
  exerciceChoisi = input(false);
  activeTab = input.required<Tab>();
  /** L'utilisateur est celui qui approuve (TGE) : « En attente de votre approbation ». */
  approbateur = input(false);
  /** Colonne des cases à cocher (onglet « en attente », profils du circuit). */
  selectionActive = input(false);
  selectableIds = input<ReadonlySet<string>>(new Set());
  selectedIds = input<ReadonlySet<string>>(new Set());
  editableIds = input<ReadonlySet<string>>(new Set());
  page = input(0);
  totalPages = input(0);

  toggleSelect = output<string>();
  toggleSelectAll = output<void>();
  edit = output<OperationCompteDTO>();
  remove = output<OperationCompteDTO>();
  /** Fenêtre de détail (motif de rejet complet, soldes, référence). */
  detail = output<OperationCompteDTO>();
  pageChange = output<number>();

  allSelected = computed(() => {
    const selectable = this.selectableIds();
    return selectable.size > 0 && [...selectable].every(id => this.selectedIds().has(id));
  });

  colCount = computed(() => {
    const tab = this.activeTab();
    // Date, Libellé, Référence, Statut, Débit, Crédit (+ case, + soldes en relevé validé, + actions en attente)
    return (this.selectionActive() ? 1 : 0) + 6 + (tab === 'VALIDATED' ? 2 : 0) + (tab === 'PENDING' ? 1 : 0) + (tab === 'REJECTED' ? 1 : 0); // + Détail (rejets)
  });

  readonly formatAmount = formatAmount;
  readonly statutBadgeClass = statutBadgeClass;
  readonly estDepassementAutorise = estDepassementAutorise;

  isSelectable(op: OperationCompteDTO): boolean { return this.selectableIds().has(op.publicId!); }
  isSelected(op: OperationCompteDTO): boolean { return this.selectedIds().has(op.publicId!); }
  isEditable(op: OperationCompteDTO): boolean { return this.editableIds().has(op.publicId!); }
}
