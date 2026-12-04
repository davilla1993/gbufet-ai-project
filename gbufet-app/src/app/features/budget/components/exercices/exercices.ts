import { Component, OnInit, computed, signal, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ExerciceService } from '../../services/exercice.service';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../models/exercice.model';
import { HttpErrorResponse } from '@angular/common/http';
import { ToastService } from '../../../../core/services/toast.service';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-exercices',
  standalone: true,
  imports: [RouterLink, PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './exercices.html',
  styleUrl: './exercices.scss'
})
export class ExercicesComponent implements OnInit {
  exercices    = signal<ExerciceBudgetaireDTO[]>([]);
  currentPage  = signal(0);
  totalPages   = signal(0);
  loading      = signal(false);
  private readonly toastService = inject(ToastService);

  /** Exercice ouvert : tant qu'il existe, la création du suivant est refusée (il se clôture dans l'écran « Clôtures »). */
  readonly exerciceOuvert = computed(() => this.exercices().find(e => e.statut === ExerciceStatus.OUVERT) ?? null);

  ExerciceStatus = ExerciceStatus;

  isModalOpen     = signal(false);
  isEditing       = signal(false);
  exerciceForm!: FormGroup;
  selectedId: string | null = null;

  constructor(
    private fb: FormBuilder,
    private exerciceService: ExerciceService
  ) {
    this.initForm();
  }

  ngOnInit() { this.loadData(0); }

  private initForm() {
    this.exerciceForm = this.fb.group({
      annee: [new Date().getFullYear(), [Validators.required, Validators.min(2024)]],
      libelle: ['', [Validators.required, Validators.minLength(3)]],
      dateOuverture: [new Date().toISOString().split('T')[0], [Validators.required]]
    });
  }

  loadData(page = 0) {
    this.loading.set(true);
    this.exerciceService.getAll(page, 10).subscribe({
      next: (data) => {
        this.exercices.set(data.content);
        this.currentPage.set(data.page.number);
        this.totalPages.set(data.page.totalPages);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openModal(exercice?: ExerciceBudgetaireDTO) {
    if (exercice) {
      this.isEditing.set(true);
      this.selectedId = exercice.publicId || null;
      this.exerciceForm.patchValue({
        annee: exercice.annee,
        libelle: exercice.libelle,
        dateOuverture: exercice.dateOuverture
      });
    } else {
      this.isEditing.set(false);
      this.selectedId = null;
      this.exerciceForm.reset({
        annee: new Date().getFullYear(),
        dateOuverture: new Date().toISOString().split('T')[0]
      });
    }
    this.isModalOpen.set(true);
  }

  closeModal() {
    this.isModalOpen.set(false);
    this.exerciceForm.reset();
  }

  save() {
    if (this.exerciceForm.invalid) {
      this.exerciceForm.markAllAsTouched();
      return;
    }

    const data = this.exerciceForm.value as ExerciceBudgetaireDTO;

    if (this.isEditing() && this.selectedId) {
      this.exerciceService.update(this.selectedId, data).subscribe({
        next: () => { this.closeModal(); this.loadData(this.currentPage()); },
        error: (err: HttpErrorResponse) => {
          const msg = err?.error?.message ?? 'Une erreur est survenue lors de la sauvegarde.';
          this.showToast('error', msg);
        },
      });
      return;
    }

    this.doCreate(data);
  }

  private doCreate(data: ExerciceBudgetaireDTO) {
    this.exerciceService.create(data).subscribe({
      next: () => {
        this.closeModal();
        this.loadData(0);
        this.showToast('success', `Exercice ${data.annee} créé et ouvert.`);
      },
      error: (err: HttpErrorResponse) => {
        const msg = err?.error?.message ?? 'Une erreur est survenue lors de la création.';
        this.showToast('error', msg);
      },
    });
  }

  // ── Utilitaires ────────────────────────────────────────────────────────────

  private showToast(type: 'success' | 'error', message: string) {
    this.toastService.show(message, type);
  }
}

