import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AmenagementBudgetaireDTO } from '../../../models/amenagement.model';
import { AmenagementService } from '../../../services/amenagement.service';
import { formatAmount, typeLabel } from '../../../utils/amenagement-format';
import { ModaleDirective } from '../../../../shared/components/modale/modale';

/** Onglet « Validation OD » : approuver (application immédiate) ou rejeter avec motif les demandes. */
@Component({
  selector: 'app-validation-tab',
  standalone: true,
  imports: [ModaleDirective, CommonModule, FormsModule],
  templateUrl: './validation-tab.html',
  styleUrl: './validation-tab.scss'
})
export class ValidationTabComponent implements OnInit {
  private readonly amenagementService = inject(AmenagementService);

  exercicePublicId = input.required<string>();
  succes = output<string>();
  erreur = output<string>();
  detail = output<AmenagementBudgetaireDTO>();
  /** Un aménagement approuvé a modifié les lignes : la page les recharge. */
  applique = output<void>();

  amenagements = signal<AmenagementBudgetaireDTO[]>([]);
  loadingAmenagements = signal(false);
  filtreStatut = signal<string>('EN_ATTENTE_OD');
  readonly FILTRES = [
    { value: 'EN_ATTENTE_OD', label: 'En attente' },
    { value: 'APPROUVE',      label: 'Approuvés' },
    { value: 'REJETE',        label: 'Rejetés' },
    { value: '',              label: 'Tous' }
  ];
  showApprouverModal = signal(false);
  showRejeterModal = signal(false);
  selectedAmenagement = signal<AmenagementBudgetaireDTO | null>(null);
  motifRejet = signal('');
  loadingAction = signal(false);

  readonly formatAmount = formatAmount;
  readonly typeLabel = typeLabel;

  ngOnInit(): void {
    this.loadAmenagements();
  }

  loadAmenagements() {
    this.loadingAmenagements.set(true);
    this.amenagementService.getAll(this.exercicePublicId(), undefined, this.filtreStatut() || undefined).subscribe({
      next: page => {
        this.amenagements.set(page.content);
        this.loadingAmenagements.set(false);
      },
      error: () => this.loadingAmenagements.set(false)
    });
  }

  onFiltreStatutChange(val: string) {
    this.filtreStatut.set(val);
    this.loadAmenagements();
  }

  ouvrirApprouver(a: AmenagementBudgetaireDTO) {
    this.selectedAmenagement.set(a);
    this.showApprouverModal.set(true);
  }

  confirmerApprobation() {
    const a = this.selectedAmenagement();
    if (!a?.publicId) return;
    this.loadingAction.set(true);
    this.amenagementService.approuver(a.publicId).subscribe({
      next: () => {
        this.loadingAction.set(false);
        this.showApprouverModal.set(false);
        this.selectedAmenagement.set(null);
        this.succes.emit('Aménagement approuvé et appliqué avec succès.');
        this.loadAmenagements();
        this.applique.emit();
      },
      error: (err) => {
        // Refus du serveur : la fenêtre se ferme pour laisser lire le message
        this.loadingAction.set(false);
        this.showApprouverModal.set(false);
        this.selectedAmenagement.set(null);
        this.erreur.emit(err.error?.message || 'Erreur lors de l\'approbation.');
      }
    });
  }

  ouvrirRejeter(a: AmenagementBudgetaireDTO) {
    this.selectedAmenagement.set(a);
    this.motifRejet.set('');
    this.showRejeterModal.set(true);
  }

  confirmerRejet() {
    const a = this.selectedAmenagement();
    if (!a?.publicId || !this.motifRejet().trim()) return;
    this.loadingAction.set(true);
    this.amenagementService.rejeter(a.publicId, this.motifRejet()).subscribe({
      next: () => {
        this.loadingAction.set(false);
        this.showRejeterModal.set(false);
        this.selectedAmenagement.set(null);
        this.motifRejet.set('');
        this.succes.emit('Aménagement rejeté.');
        this.loadAmenagements();
      },
      error: (err) => {
        this.loadingAction.set(false);
        this.erreur.emit(err.error?.message || 'Erreur lors du rejet.');
      }
    });
  }
}
