import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '../../../core/services/toast.service';
import { AuthService } from '../../auth/services/auth.service';
import { NomenclatureDTO } from '../models/nomenclature.model';
import { NomenclatureVersionDTO } from '../models/nomenclature-version.model';
import { NomenclatureService } from './nomenclature.service';
import { NomenclatureVersionService } from './nomenclature-version.service';
import {
  articles, confirmationActivation, enfantsDe, estActive, parentsPossibles, versionActive
} from '../components/nomenclature/nomenclature-regles';

/** Élément en cours de saisie : modification (`element`) ou création sous un parent, à un niveau donné. */
export interface ElementEnSaisie {
  element: NomenclatureDTO | null;
  parentPublicId: string;
  niveau: number;
}

/**
 * État et actions de l'écran Nomenclature (versions, éléments de la version choisie, fenêtres de saisie).
 * Fourni par le composant de l'écran (providers) : il disparaît avec lui.
 * Les règles pures sont dans nomenclature-regles.ts.
 */
@Injectable()
export class NomenclatureEcranService {
  private readonly nomService = inject(NomenclatureService);
  private readonly versionService = inject(NomenclatureVersionService);
  private readonly authService = inject(AuthService);
  private readonly toast = inject(ToastService);

  // ── Données ───────────────────────────────────────────────────────────────
  readonly items = signal<NomenclatureDTO[]>([]);
  readonly versions = signal<NomenclatureVersionDTO[]>([]);
  readonly selectedVersionId = signal('');
  readonly loading = signal(false);

  // ── Fenêtres de saisie ────────────────────────────────────────────────────
  readonly elementEnSaisie = signal<ElementEnSaisie | null>(null);
  readonly saveError = signal('');
  readonly isVersionModalOpen = signal(false);
  readonly isVersionFormOpen = signal(false);
  readonly versionToDuplicate = signal<NomenclatureVersionDTO | null>(null);
  /** Version dont l'activation attend la confirmation de l'utilisateur. */
  readonly versionAActiver = signal<NomenclatureVersionDTO | null>(null);
  readonly texteConfirmationActivation = computed(() => {
    const v = this.versionAActiver();
    return v ? confirmationActivation(v) : '';
  });

  // ── Dérivés ───────────────────────────────────────────────────────────────
  readonly articles = computed(() => articles(this.items()));
  readonly parentOptions = computed(() => parentsPossibles(this.items()));

  /** Actions d'écriture (éléments et versions) réservées aux comptes qui détiennent nomenclature:write. */
  readonly canWrite = computed(() => this.authService.hasPermission('nomenclature:write'));

  getChildren(parentPublicId: string): NomenclatureDTO[] {
    return enfantsDe(this.items(), parentPublicId);
  }

  /** Parent (article ou paragraphe) d'un élément, pour l'information affichée dans le formulaire. */
  parentDe(parentPublicId: string): NomenclatureDTO | undefined {
    return this.parentOptions().find(p => p.publicId === parentPublicId);
  }

  // ── Chargement ────────────────────────────────────────────────────────────
  loadVersions() {
    this.versionService.getAll().subscribe({
      next: (data) => {
        this.versions.set(data);
        const active = versionActive(data);
        if (active?.publicId) {
          this.selectedVersionId.set(active.publicId);
          this.loadData();
        }
      }
    });
  }

  loadData() {
    const versionId = this.selectedVersionId();
    if (!versionId) return;
    this.loading.set(true);
    this.nomService.getByVersion(versionId).subscribe({
      next: (elements) => {
        this.items.set(elements);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  choisirVersion(publicId: string) {
    this.selectedVersionId.set(publicId);
    this.loadData();
  }

  // ── Éléments ──────────────────────────────────────────────────────────────
  ouvrirElement(element?: NomenclatureDTO, parentPublicId?: string, niveau?: number) {
    this.elementEnSaisie.set({
      element: element ?? null,
      parentPublicId: (element ? element.parentPublicId : parentPublicId) || '',
      niveau: element ? element.niveau : (niveau ?? 1)
    });
  }

  fermerElement() {
    this.elementEnSaisie.set(null);
    this.saveError.set('');
  }

  enregistrerElement(data: Partial<NomenclatureDTO>) {
    this.saveError.set('');
    if (!data.versionPublicId) {
      data.versionPublicId = this.selectedVersionId();
    }

    const id = this.elementEnSaisie()?.element?.publicId;
    const op = id ? this.nomService.update(id, data) : this.nomService.create(data);

    op.subscribe({
      next: () => { this.fermerElement(); this.loadData(); },
      error: (err: HttpErrorResponse) => {
        this.saveError.set(err?.error?.message || 'Une erreur est survenue.');
      }
    });
  }

  // ── Versions ──────────────────────────────────────────────────────────────
  openVersionModal() {
    this.isVersionModalOpen.set(true);
  }

  closeVersionModal() {
    this.isVersionModalOpen.set(false);
    this.fermerFormulaireVersion();
  }

  /** Ouvre le formulaire de création, ou de duplication si une version source est donnée. */
  ouvrirFormulaireVersion(duplicateFrom?: NomenclatureVersionDTO) {
    this.versionToDuplicate.set(duplicateFrom || null);
    this.isVersionFormOpen.set(true);
  }

  fermerFormulaireVersion() {
    this.isVersionFormOpen.set(false);
    this.versionToDuplicate.set(null);
  }

  saveVersion(data: Partial<NomenclatureVersionDTO>) {
    const source = this.versionToDuplicate();
    const op = source
      ? this.versionService.duplicate(source.publicId!, data)
      : this.versionService.create(data);

    op.subscribe({
      next: () => {
        this.loadVersions();
        this.isVersionFormOpen.set(false);
      },
      error: (err) => {
        this.toast.show(err?.error?.message || 'Erreur lors de la sauvegarde de la version', 'error');
      }
    });
  }

  /** Demande la confirmation d'activation ; l'activation n'est lancée qu'à la confirmation. */
  activateVersion(v: NomenclatureVersionDTO) {
    if (estActive(v)) return;
    this.versionAActiver.set(v);
  }

  annulerActivation() {
    this.versionAActiver.set(null);
  }

  confirmerActivation() {
    const v = this.versionAActiver();
    if (!v) return;
    this.versionAActiver.set(null);
    this.versionService.activate(v.publicId!).subscribe({
      next: () => this.loadVersions(),
      error: (err) => {
        this.toast.show(err?.error?.message || 'Erreur lors de l\'activation', 'error');
      }
    });
  }
}
