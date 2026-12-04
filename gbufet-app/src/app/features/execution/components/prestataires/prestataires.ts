import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { PrestaireService } from '../../services/prestataire.service';
import { PrestaireDTO, TypePrestataire } from '../../models/prestataire.model';
import { Page } from '../../../shared/models/pagination.model';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { ToastService } from '../../../../core/services/toast.service';

@Component({
  selector: 'app-prestataires',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './prestataires.html',
  styleUrl: './prestataires.scss'
})
export class PrestatairesComponent implements OnInit {
  private readonly toast = inject(ToastService);

  prestataires = signal<PrestaireDTO[]>([]);
  currentPage  = signal(0);
  totalPages   = signal(0);
  totalElements = signal(0);
  loading = signal(false);

  isModalOpen = signal(false);
  isEditing   = signal(false);
  // Prestataire porté par un dossier soumis : champs d'identité en lecture seule (le serveur rejoue le contrôle)
  identiteVerrouillee = signal(false);
  readonly champsIdentite = ['typePrestataire', 'denominationSociale', 'nom', 'prenom', 'identifiantFiscal', 'numeroPiece'];
  showConfirmDelete = signal(false);
  deleteTarget: PrestaireDTO | null = null;

  prestataireForm!: FormGroup;
  selectedId: string | null = null;
  // Togo : 8 chiffres, +228 facultatif. Étranger : + puis 8 à 15 chiffres indicatif compris (E.164).
  // Même règle côté backend (PrestaireDTO.PHONE_REGEX).
  PHONE_REGEX = /^(?:(?:\+228[\s.-]?)?\d{2}(?:[\s.-]?\d{2}){3}|\+(?!228)[1-9](?:[\s.-]?\d){7,14})$/;

  constructor(
    private fb: FormBuilder,
    private prestaireService: PrestaireService
  ) {
    this.initForm();
  }

  ngOnInit() { this.loadData(0); }

  private initForm() {
    this.prestataireForm = this.fb.group({
      typePrestataire: ['ENTREPRISE', [Validators.required]],
      denominationSociale: ['', [Validators.minLength(3)]],
      formeJuridique: [''],
      identifiantFiscal: [''],
      nom: ['', [Validators.minLength(3)]],
      prenom: ['', [Validators.minLength(3)]],
      numeroPiece: [''],
      specialite: [''],
      adresse: ['', [Validators.required]],
      telephone: ['', [Validators.required, Validators.pattern(this.PHONE_REGEX)]],
      email: ['', [Validators.email]],
      active: [true]
    });

    // Dynamically update validators based on type
    this.prestataireForm.get('typePrestataire')?.valueChanges.subscribe(val => {
      this.updateConditionalValidators(val);
    });
  }

  private updateConditionalValidators(type: TypePrestataire) {
    const denom = this.prestataireForm.get('denominationSociale');
    const nom = this.prestataireForm.get('nom');
    const prenom = this.prestataireForm.get('prenom');

    if (type === 'ENTREPRISE') {
      denom?.setValidators([Validators.required, Validators.minLength(3)]);
      nom?.clearValidators();
      prenom?.clearValidators();
    } else {
      denom?.clearValidators();
      nom?.setValidators([Validators.required, Validators.minLength(3)]);
      prenom?.setValidators([Validators.required, Validators.minLength(3)]);
    }
    denom?.updateValueAndValidity();
    nom?.updateValueAndValidity();
    prenom?.updateValueAndValidity();
  }

  loadData(page: number) {
    this.loading.set(true);
    this.prestaireService.getAll(page, 10).subscribe({
      next: (data: Page<PrestaireDTO>) => {
        this.prestataires.set(data.content);
        this.currentPage.set(data.page.number);
        this.totalPages.set(data.page.totalPages);
        this.totalElements.set(data.page.totalElements);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  openModal(p?: PrestaireDTO) {
    this.champsIdentite.forEach(c => this.prestataireForm.get(c)?.enable({ emitEvent: false }));
    this.identiteVerrouillee.set(!!p?.identiteVerrouillee);
    if (p) {
      this.isEditing.set(true);
      this.selectedId = p.publicId || null;
      this.prestataireForm.patchValue(p);
      this.updateConditionalValidators(p.typePrestataire!);
    } else {
      this.isEditing.set(false);
      this.selectedId = null;
      this.prestataireForm.reset({ typePrestataire: 'ENTREPRISE', active: true });
      this.updateConditionalValidators('ENTREPRISE');
    }
    if (p?.identiteVerrouillee) {
      this.champsIdentite.forEach(c => this.prestataireForm.get(c)?.disable({ emitEvent: false }));
    }
    this.isModalOpen.set(true);
  }

  closeModal() {
    this.isModalOpen.set(false);
    this.prestataireForm.reset();
  }

  get isEntreprise(): boolean {
    return this.prestataireForm.get('typePrestataire')?.value === 'ENTREPRISE';
  }

  get isIndividuel(): boolean {
    return this.prestataireForm.get('typePrestataire')?.value === 'INDIVIDUEL';
  }

  save() {
    if (this.prestataireForm.invalid) {
      this.prestataireForm.markAllAsTouched();
      return;
    }

    // getRawValue : les champs d'identité désactivés restent envoyés (inchangés)
    const data = this.prestataireForm.getRawValue() as PrestaireDTO;
    const op = this.isEditing() && this.selectedId
      ? this.prestaireService.update(this.selectedId, data)
      : this.prestaireService.create(data);

    op.subscribe({
      next: () => { this.closeModal(); this.loadData(this.currentPage()); },
      error: (err: HttpErrorResponse) => this.signalerRefus(err)
    });
  }

  askDelete(p: PrestaireDTO) {
    this.deleteTarget = p;
    this.showConfirmDelete.set(true);
  }

  confirmDelete() {
    if (!this.deleteTarget?.publicId) return;
    this.prestaireService.delete(this.deleteTarget.publicId).subscribe({
      next: () => { this.showConfirmDelete.set(false); this.deleteTarget = null; this.loadData(this.currentPage()); },
      error: (err: HttpErrorResponse) => { this.cancelDelete(); this.signalerRefus(err); }
    });
  }

  cancelDelete() {
    this.showConfirmDelete.set(false);
    this.deleteTarget = null;
  }

  toggleActive(p: PrestaireDTO) {
    if (p.publicId) {
      this.prestaireService.update(p.publicId, { ...p, active: !p.active }).subscribe({
        next: () => this.loadData(this.currentPage()),
        error: (err: HttpErrorResponse) => this.signalerRefus(err)
      });
    }
  }

  /**
   * Refus métier du serveur (400, 404, 409) : son message est affiché. L'intercepteur ne traite que
   * 401, 403 et 5xx.
   */
  private signalerRefus(err: HttpErrorResponse): void {
    if ([400, 404, 409].includes(err.status)) {
      this.toast.show(err.error?.message || "L'opération a été refusée.", 'error', 8000);
    }
  }

  displayName(p: PrestaireDTO): string {
    if (p.displayName) return p.displayName;
    if (p.typePrestataire === 'INDIVIDUEL') return `${p.prenom || ''} ${p.nom || ''}`.trim();
    return p.denominationSociale || '';
  }
}

