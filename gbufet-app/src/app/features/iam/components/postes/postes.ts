import { Component, OnInit, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { PosteService } from '../../services/poste.service';
import { PosteDTO } from '../../models/user.model';
import { HttpErrorResponse } from '@angular/common/http';
import { ToastService } from '../../../../core/services/toast.service';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-postes',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './postes.html',
  styleUrl: './postes.scss'
})
export class PostesComponent implements OnInit {
  postes = signal<PosteDTO[]>([]);
  loading = signal(false);
  private readonly toastService = inject(ToastService);
  deleteTarget = signal<{ publicId: string; name: string; code: string } | null>(null);

  isModalOpen = signal(false);
  isEditing = signal(false);
  posteForm!: FormGroup;
  selectedPosteId: string | null = null;

  constructor(
    private fb: FormBuilder,
    private posteService: PosteService
  ) {
    this.initForm();
  }

  ngOnInit() {
    this.loadData();
  }

  private initForm() {
    this.posteForm = this.fb.group({
      code: ['', [Validators.required]],
      name: ['', [Validators.required, Validators.minLength(2)]],
      active: [true]
    });
  }

  loadData() {
    this.loading.set(true);
    this.posteService.getAll().subscribe({
      next: (data) => {
        this.postes.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openModal(poste?: PosteDTO) {
    if (poste) {
      this.isEditing.set(true);
      this.selectedPosteId = poste.publicId || null;
      this.posteForm.patchValue({
        code: poste.code,
        name: poste.name,
        active: poste.active
      });
    } else {
      this.isEditing.set(false);
      this.selectedPosteId = null;
      this.posteForm.reset({ active: true });
    }
    this.isModalOpen.set(true);
  }

  closeModal() {
    this.isModalOpen.set(false);
    this.posteForm.reset();
  }

  save() {
    if (this.posteForm.invalid) {
      this.posteForm.markAllAsTouched();
      return;
    }

    const data = this.posteForm.value as PosteDTO;
    const op = this.isEditing() && this.selectedPosteId
      ? this.posteService.update(this.selectedPosteId, data)
      : this.posteService.create(data);

    op.subscribe({
      next: () => {
        this.closeModal();
        this.loadData();
        this.showToast('success', `Poste ${this.isEditing() ? 'mis à jour' : 'créé'} avec succès.`);
      },
      error: (err: HttpErrorResponse) => {
        const msg = err?.error?.message ?? 'Une erreur est survenue lors de la sauvegarde.';
        this.showToast('error', msg);
      },
    });
  }

  confirmDelete(publicId: string, name: string) {
    const p = this.postes().find(x => x.publicId === publicId);
    this.deleteTarget.set({ publicId, name, code: p?.code ?? '' });
  }

  cancelDelete() {
    this.deleteTarget.set(null);
  }

  executeDelete() {
    const target = this.deleteTarget();
    if (!target) return;
    this.deleteTarget.set(null);

    this.posteService.delete(target.publicId).subscribe({
      next: () => {
        this.loadData();
        this.showToast('success', `Poste "${target.name}" supprimé.`);
      },
      error: (err: HttpErrorResponse) => {
        // Handle the specific case where the post is linked to other records
        let msg = 'Impossible de supprimer ce poste.';
        if (err?.status === 409 || err?.status === 400 || err?.error?.message?.toLowerCase().includes('contrainte')) {
          msg = "Ce poste est déjà rattaché à des enregistrements (utilisateurs, etc.) et ne peut pas être supprimé.";
        } else {
          msg = err?.error?.message ?? msg;
        }
        this.showToast('error', msg);
      },
    });
  }

  private showToast(type: 'success' | 'error', message: string) {
    this.toastService.show(message, type);
  }
}
