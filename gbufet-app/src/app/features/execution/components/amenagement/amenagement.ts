import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { TrimestreService, TrimestreDTO } from '../../../budget/services/trimestre.service';
import { ExerciceService } from '../../../budget/services/exercice.service';
import { LigneBudgetaireService } from '../../../budget/services/ligne-budgetaire.service';
import { LigneBudgetaireDTO } from '../../../budget/models/ligne-budgetaire.model';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../../budget/models/exercice.model';
import { AuthService } from '../../../auth/services/auth.service';
import { AmenagementBudgetaireDTO } from '../../models/amenagement.model';
import { VirementsTabComponent } from './virements-tab/virements-tab';
import { ReaffectationsTabComponent } from './reaffectations-tab/reaffectations-tab';
import { ValidationTabComponent } from './validation-tab/validation-tab';
import { AmenagementDetailModalComponent } from './amenagement-detail-modal/amenagement-detail-modal';

type AmenagementTab = 'VIREMENTS' | 'INTRA_LIGNE' | 'VALIDATION';

/**
 * Écran des aménagements : choix de l'exercice, onglets (un composant chacun), messages de retour
 * et détail d'une demande. Charge une fois trimestres et lignes adoptées, partagés par les onglets.
 */
@Component({
  selector: 'app-amenagement',
  standalone: true,
  imports: [CommonModule, FormsModule, VirementsTabComponent,
            ReaffectationsTabComponent, ValidationTabComponent, AmenagementDetailModalComponent],
  templateUrl: './amenagement.html',
  styleUrl: './amenagement.scss'
})
export class AmenagementComponent implements OnInit {
  activeTab = signal<AmenagementTab>('VIREMENTS');

  exercices = signal<ExerciceBudgetaireDTO[]>([]);
  selectedExerciceId = '';

  trimestres = signal<TrimestreDTO[]>([]);
  loadingTrimestres = signal(false);
  /** Lignes adoptées (D4A), trimestres résolus : sources et cibles des aménagements. */
  lignes = signal<LigneBudgetaireDTO[]>([]);

  successMessage = signal('');
  errorMessage = signal('');
  private successTimer?: ReturnType<typeof setTimeout>;

  selectedDetail = signal<AmenagementBudgetaireDTO | null>(null);

  constructor(
    private trimestreService: TrimestreService,
    private exerciceService: ExerciceService,
    private ligneService: LigneBudgetaireService,
    public authService: AuthService
  ) {}

  ngOnInit() {
    // L'OD arrive sur les demandes à valider ; l'ouverture des trimestres est dans l'écran « Clôtures »
    if (this.canValider) this.activeTab.set('VALIDATION');
    this.exerciceService.getAll(0, 50).subscribe(data => {
      this.exercices.set(data.content);
      const open = data.content.find(e => e.statut === ExerciceStatus.OUVERT);
      if (open && open.publicId) {
        this.selectedExerciceId = open.publicId;
        this.loadReferentiels();
      }
    });
  }

  get canValider(): boolean { return this.authService.hasPermission('amenagement:validate'); }
  get canSoumettre(): boolean { return this.authService.hasPermission('virement:write'); }

  setTab(tab: AmenagementTab) {
    this.activeTab.set(tab);
    this.successMessage.set('');
    this.errorMessage.set('');
  }

  onExerciceChange() {
    this.successMessage.set('');
    this.errorMessage.set('');
    this.loadReferentiels();
  }

  /**
   * Trimestres puis lignes de l'exercice, ensemble : les lignes affichent les libellés
   * de leurs trimestres (chargés séparément, les lignes pouvaient arriver avant et rester sans trimestre).
   */
  loadReferentiels() {
    const ex = this.exercices().find(e => e.publicId === this.selectedExerciceId);
    if (!ex?.publicId) return;
    this.loadingTrimestres.set(true);
    forkJoin({
      trimestres: this.trimestreService.getByAnnee(ex.annee),
      lignes: this.ligneService.getByExercice(ex.publicId, 0, 500)
    }).subscribe({
      next: ({ trimestres, lignes }) => {
        const tris = trimestres.sort((a, b) => a.libelle.localeCompare(b.libelle));
        this.trimestres.set(tris);
        // Lignes adoptées, hors trimestres clôturés : plus rien ne s'y liquide, elles ne sont proposées
        // ni comme source ni comme cible d'un virement ou d'une réaffectation.
        const clotures = new Set(trimestres.filter(t => t.statut === 'CLOTURE').map(t => t.publicId));
        this.lignes.set(lignes.content.filter(l =>
          l.statut.code === 'D4A' && !l.trimestrePublicIds.some(id => clotures.has(id))));
        this.loadingTrimestres.set(false);
      },
      error: () => this.loadingTrimestres.set(false)
    });
  }

  afficherSucces(message: string) {
    this.errorMessage.set('');
    this.successMessage.set(message);
    clearTimeout(this.successTimer);
    this.successTimer = setTimeout(() => this.successMessage.set(''), 5000);
  }
}
