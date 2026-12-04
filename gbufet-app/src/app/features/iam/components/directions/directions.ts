import { Component, OnInit, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { DirectionService } from '../../services/direction.service';
import { DirectionDTO } from '../../models/direction.model';
import { HttpErrorResponse } from '@angular/common/http';
import { ToastService } from '../../../../core/services/toast.service';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-directions',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './directions.html',
  styleUrl: './directions.scss'
})
export class DirectionsComponent implements OnInit {
  directions = signal<DirectionDTO[]>([]);
  loading    = signal(false);
  private readonly toastService = inject(ToastService);
  deleteTarget = signal<{ publicId: string; name: string; code: string } | null>(null);

  isModalOpen      = signal(false);
  isEditing        = signal(false);
  directionForm!: FormGroup;
  selectedDirectionId: string | null = null;

  constructor(
    private fb: FormBuilder,
    private directionService: DirectionService
  ) {
    this.initForm();
  }

  ngOnInit() { this.loadData(); }

  private initForm() {
    this.directionForm = this.fb.group({
      code: ['', [Validators.required]],
      name: ['', [Validators.required, Validators.minLength(3)]],
      active: [true]
    });
  }

  loadData() {
    this.loading.set(true);
    this.directionService.getAll().subscribe({
      next: (data) => { this.directions.set(data); this.loading.set(false); },
      error: ()     => this.loading.set(false),
    });
  }

  openModal(direction?: DirectionDTO) {
    if (direction) {
      this.isEditing.set(true);
      this.selectedDirectionId = direction.publicId || null;
      this.directionForm.patchValue({
        code: direction.code,
        name: direction.name,
        active: direction.active
      });
    } else {
      this.isEditing.set(false);
      this.selectedDirectionId = null;
      this.directionForm.reset({ active: true });
    }
    this.isModalOpen.set(true);
  }

  closeModal() {
    this.isModalOpen.set(false);
    this.directionForm.reset();
  }

  save() {
    if (this.directionForm.invalid) {
      this.directionForm.markAllAsTouched();
      return;
    }

    const data = this.directionForm.value as DirectionDTO;
    const op = this.isEditing() && this.selectedDirectionId
      ? this.directionService.update(this.selectedDirectionId, data)
      : this.directionService.create(data);

    op.subscribe({
      next: () => { this.closeModal(); this.loadData(); },
      error: (err: HttpErrorResponse) => {
        const msg = err?.error?.message ?? 'Une erreur est survenue lors de la sauvegarde.';
        this.showToast('error', msg);
      },
    });
  }

  confirmDelete(publicId: string, name: string) {
    const d = this.directions().find(x => x.publicId === publicId);
    this.deleteTarget.set({ publicId, name, code: d?.code ?? '' });
  }

  cancelDelete() {
    this.deleteTarget.set(null);
  }

  executeDelete() {
    const target = this.deleteTarget();
    if (!target) return;
    this.deleteTarget.set(null);

    this.directionService.delete(target.publicId).subscribe({
      next: () => {
        this.loadData();
        this.showToast('success', `Direction "${target.name}" supprimée.`);
      },
      error: (err: HttpErrorResponse) => {
        const msg = err?.error?.message ?? 'Impossible de supprimer cette direction.';
        this.showToast('error', msg);
      },
    });
  }

  private showToast(type: 'success' | 'error', message: string) {
    this.toastService.show(message, type);
  }
}

