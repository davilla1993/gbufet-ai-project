import { Component, OnInit, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, FormsModule } from '@angular/forms';
import { finalize } from 'rxjs/operators';
import { toSignal } from '@angular/core/rxjs-interop';

import { TrimestreDTO } from '../../../budget/services/trimestre.service';

import { LigneBudgetaireDTO } from '../../../budget/models/ligne-budgetaire.model';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../../budget/models/exercice.model';
import { DirectionDTO } from '../../../iam/models/direction.model';
import { LiquidationDTO } from '../../../execution/models/liquidation.model';
import { NomenclatureDTO } from '../../../budget/models/nomenclature.model';
import { ReportStats } from '../../models/report-stats.model';
import { ReportingDataService } from '../../services/reporting-data.service';
import { buildStatsByNomenclature } from '../../utils/reporting-stats';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-reporting-display',
  standalone: true,
  imports: [ChampInvalideDirective, CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './reporting-display.html',
  styleUrl: './reporting-display.scss'
})
export class ReportingDisplayComponent implements OnInit {
  private fb = inject(FormBuilder);
  private data = inject(ReportingDataService);

  loading = signal(false);

  exercices = signal<ExerciceBudgetaireDTO[]>([]);
  directions = signal<DirectionDTO[]>([]);
  allTrimestres = signal<TrimestreDTO[]>([]);

  nomenclatures = signal<NomenclatureDTO[]>([]);
  lignes = signal<LigneBudgetaireDTO[]>([]);
  liquidations = signal<LiquidationDTO[]>([]);

  filterForm: FormGroup = this.fb.group({
    exerciceId: [''],
    directionId: [''],
    trimestre: ['']
  });

  filterValue = toSignal(this.filterForm.valueChanges, { initialValue: this.filterForm.value });

  expanded: { [publicId: string]: boolean } = {};

  ngOnInit(): void {
    this.loadInitialData();
  }

  toggle(publicId: string) {
    this.expanded[publicId] = !this.expanded[publicId];
  }

  isExpanded(publicId: string): boolean {
    return !!this.expanded[publicId];
  }

  articles = computed(() => {
    return this.nomenclatures().filter(i => i.niveau === 1);
  });

  getChildren(parentPublicId: string): NomenclatureDTO[] {
    return this.nomenclatures().filter(i => i.parentPublicId === parentPublicId);
  }

  private loadInitialData() {
    this.loading.set(true);
    this.data.loadReferentielsWithVersions().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (res) => {
        this.exercices.set(res.exercices.content);
        this.directions.set(res.directions);

        const activeVersion = res.versions.find(v => v.statut === 'ACTIVE');
        if (activeVersion?.publicId) {
          this.data.loadNomenclaturesOfVersion(activeVersion.publicId).subscribe(noms => {
            this.nomenclatures.set(noms);
          });
        }

        const open = res.exercices.content.find(e => e.statut === ExerciceStatus.OUVERT) ?? res.exercices.content[0];
        if (open) {
          this.filterForm.patchValue({ exerciceId: open.publicId });
          this.refreshData();
        }
      }
    });
  }

  refreshData() {
    const f = this.filterForm.value;
    const exId = f.exerciceId;
    if (!exId) return;

    this.loading.set(true);

    const dirId = f.directionId || undefined;
    const trim = f.trimestre ? Number(f.trimestre) : undefined;
    const year = this.exercices().find(e => e.publicId === exId)?.annee;

    this.data.loadReportData(exId, dirId, trim, year).pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (res) => {
        // Appliquer le filtre de statut sur les lignes budgétaires pour l'affichage (seulement celles adoptées)
        // et appliquer le filtre de trimestre si nécessaire
        let filteredLignes = res.lignes.content.filter(l => l.statut.code === 'D4A');

        if (trim && res.trimestres) {
          const targetTriId = res.trimestres.find(t => t.libelle.toLowerCase() === `t${trim}`)?.publicId;
          if (targetTriId) {
             filteredLignes = filteredLignes.filter(l => l.trimestrePublicIds?.includes(targetTriId));
          }
        }

        this.lignes.set(filteredLignes);
        this.liquidations.set(res.liquidations.content);
        this.allTrimestres.set(res.trimestres.sort((a, b) => a.libelle.localeCompare(b.libelle)));
      }
    });
  }

  statsByNomenclature = computed(() =>
    buildStatsByNomenclature(this.lignes(), this.liquidations(), this.nomenclatures()));

  getStats(publicId: string): ReportStats {
    const stats = this.statsByNomenclature().get(publicId);
    return stats || { prev: 0, exec: 0, liq: 0, disp: 0, taux: 0 };
  }

  formatAmount(value: number | null | undefined): string {
    return (value || 0).toLocaleString('fr-FR');
  }
}
