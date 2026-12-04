import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ExerciceService } from '../../../budget/services/exercice.service';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../../budget/models/exercice.model';
import { AuthService } from '../../../auth/services/auth.service';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard';
import { AuditorDashboardComponent } from './auditor-dashboard/auditor-dashboard';
import { CompteDashboardComponent } from './compte-dashboard/compte-dashboard';
import { MetierDashboardComponent } from './metier-dashboard/metier-dashboard';

/**
 * Tableau de bord : choisit, selon le profil, le tableau à afficher (administrateur, auditeur,
 * compte de réserve, métier) et, pour les deux derniers, l'exercice. Chaque tableau charge ses données.
 */
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, AdminDashboardComponent, AuditorDashboardComponent,
            CompteDashboardComponent, MetierDashboardComponent],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class DashboardComponent implements OnInit {

  loading      = signal(true);
  profilLibelle = signal('');

  // Quel tableau de bord ?
  isAdminDash     = signal(false);
  isAuditorDash   = signal(false);
  isGlobalDash    = signal(false);
  isDirectionDash = signal(false);
  isCompteDash    = signal(false);
  accessDenied    = signal(false);

  // Exercice (tableaux compte de réserve et métier)
  exercices          = signal<ExerciceBudgetaireDTO[]>([]);
  selectedExerciceId = '';
  exerciceAnnee      = signal(0);
  exerciceLibelle    = signal('');

  constructor(
    private exerciceService: ExerciceService,
    private authService: AuthService,
  ) {}

  ngOnInit(): void {
    const can = (p: string) => this.authService.hasPermission(p);
    this.profilLibelle.set(this.authService.currentUser()?.profilActif?.libelle ?? '');

    if (can('dashboard:admin')) {
      this.isAdminDash.set(true);
      this.loading.set(false);
    } else if (can('dashboard:auditor')) {
      this.isAuditorDash.set(true);
      this.loading.set(false);
    } else if (can('dashboard:compte')) {
      this.isCompteDash.set(true);
      this.loadExercices();
    } else if (can('dashboard:global') || can('dashboard:direction')) {
      // Périmètre des données : même permission que le cloisonnement côté serveur
      this.isGlobalDash.set(can('scope:all-directions'));
      this.isDirectionDash.set(!this.isGlobalDash());
      this.loadExercices();
    } else {
      this.accessDenied.set(true);
      this.loading.set(false);
    }
  }

  /** Exercice ouvert par défaut (sinon le plus récent). */
  private loadExercices(): void {
    if (!this.authService.hasPermission('exercice:read')) {
      this.loading.set(false);
      return;
    }
    this.exerciceService.getAll(0, 50).subscribe({
      next: data => {
        this.exercices.set(data.content);
        const open = data.content.find(e => e.statut === ExerciceStatus.OUVERT) ?? data.content[0];
        if (open?.publicId) {
          this.selectedExerciceId = open.publicId;
          this.onExerciceChange();
        }
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  onExerciceChange(): void {
    const ex = this.exercices().find(e => e.publicId === this.selectedExerciceId);
    if (ex) {
      this.exerciceAnnee.set(ex.annee);
      this.exerciceLibelle.set(ex.libelle);
    }
  }
}
