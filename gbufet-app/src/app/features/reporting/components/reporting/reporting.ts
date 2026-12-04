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
import { downloadTextFile } from '../../../shared/utils/download';
import { HierarchyRow, ReportingFilters } from '../../models/reporting.model';
import { ReportingDataService } from '../../services/reporting-data.service';
import { filterLignes, filterLiquidations } from '../../utils/reporting-filter';
import { buildHierarchyRows, computeTotals } from '../../utils/reporting-hierarchy';
import { buildReportingCsv } from '../../utils/reporting-export';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-reporting',
  standalone: true,
  imports: [ChampInvalideDirective, CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './reporting.html',
  styleUrl: './reporting.scss'
})
export class ReportingComponent implements OnInit {
  private fb = inject(FormBuilder);
  private data = inject(ReportingDataService);

  loading = signal(false);
  today = new Intl.DateTimeFormat('fr-FR', { day: '2-digit', month: 'long', year: 'numeric' }).format(new Date());

  exercices = signal<ExerciceBudgetaireDTO[]>([]);
  directions = signal<DirectionDTO[]>([]);

  articles = signal<NomenclatureDTO[]>([]);
  paragraphes = signal<NomenclatureDTO[]>([]);
  ligneNoms = signal<NomenclatureDTO[]>([]);
  allNomenclatures = signal<NomenclatureDTO[]>([]);

  lignes = signal<LigneBudgetaireDTO[]>([]);
  liquidations = signal<LiquidationDTO[]>([]);
  allTrimestres = signal<TrimestreDTO[]>([]);
  nomLibelles = signal<Map<string, string>>(new Map());

  filterForm: FormGroup = this.fb.group({
    exerciceId: [''],
    directionId: [''],
    statutCode: [''],
    trimestre: [''],
    articleId: [''],
    paragrapheId: [''],
    ligneCode: ['']
  });

  filterValue = toSignal(this.filterForm.valueChanges, { initialValue: this.filterForm.value });

  ngOnInit(): void {
    this.loadInitialData();
  }

  private loadInitialData() {
    this.loading.set(true);
    this.data.loadReferentiels().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (res) => {
        this.exercices.set(res.exercices.content);
        this.directions.set(res.directions);
        this.articles.set(res.nom1);

        const libMap = new Map<string, string>();
        res.nom1.forEach(n => libMap.set(n.code, n.libelle));
        this.nomLibelles.set(libMap);

        this.data.loadActiveNomenclatures().subscribe(noms => {
          this.allNomenclatures.set(noms);
          const updatedMap = new Map(this.nomLibelles());
          noms.forEach(n => updatedMap.set(n.code, n.libelle));
          this.nomLibelles.set(updatedMap);
        });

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
        this.lignes.set(res.lignes.content);
        this.liquidations.set(res.liquidations.content);
        this.allTrimestres.set(res.trimestres.sort((a, b) => a.libelle.localeCompare(b.libelle)));

        const libMap = this.nomLibelles();
        res.lignes.content.forEach(l => {
          if (l.nomenclature) libMap.set(l.nomenclature.code, l.nomenclature.libelle);
        });
        this.nomLibelles.set(new Map(libMap));
      }
    });
  }

  onArticleChange() {
    const artId = this.filterForm.get('articleId')?.value;
    this.paragraphes.set([]);
    this.ligneNoms.set([]);
    this.filterForm.patchValue({ paragrapheId: '', ligneCode: '' });

    if (artId) {
      this.data.loadChildren(artId).subscribe(children => {
        this.paragraphes.set(children);
        this.addLibelles(children);
      });
    }
  }

  onParagrapheChange() {
    const paraId = this.filterForm.get('paragrapheId')?.value;
    this.ligneNoms.set([]);
    this.filterForm.patchValue({ ligneCode: '' });

    if (paraId) {
      this.data.loadChildren(paraId).subscribe(children => {
        this.ligneNoms.set(children);
        this.addLibelles(children);
      });
    }
  }

  private addLibelles(noms: NomenclatureDTO[]) {
    const libMap = this.nomLibelles();
    noms.forEach(n => libMap.set(n.code, n.libelle));
    this.nomLibelles.set(new Map(libMap));
  }

  private filters(): ReportingFilters { return this.filterValue(); }

  private nomenclatureCodes() {
    const f = this.filters();
    return {
      artCode: this.articles().find(a => a.publicId === f.articleId)?.code,
      paraCode: this.paragraphes().find(p => p.publicId === f.paragrapheId)?.code,
    };
  }

  filteredLignes = computed(() =>
    filterLignes(this.lignes(), this.filters(), this.nomenclatureCodes(), this.allTrimestres()));

  filteredLiquidations = computed(() =>
    filterLiquidations(this.liquidations(), this.lignes(), this.filters(), this.nomenclatureCodes()));

  hierarchyRows = computed((): HierarchyRow[] =>
    buildHierarchyRows(this.filteredLignes(), this.filteredLiquidations(), this.nomLibelles()));

  totals = computed(() => computeTotals(this.filteredLignes(), this.filteredLiquidations()));

  print() { window.print(); }

  exportExcel() {
    const csv = '﻿' + buildReportingCsv(this.hierarchyRows());
    downloadTextFile(csv, 'rapport_budgetaire.csv', 'text/csv;charset=utf-8;');
  }

  fmt(v: number): string { return new Intl.NumberFormat('fr-FR').format(v || 0); }
  /** Aménagements signés (+ / −), vide s'il n'y en a pas. */
  fmtDelta(v: number): string { return v ? (v > 0 ? '+' : '−') + this.fmt(Math.abs(v)) : ''; }
  getReportTitle(): string { return `Etat d'exécution des dépenses`; }
  tauxColor(t: number): string { return t >= 70 ? '#16a34a' : t >= 30 ? '#f59e0b' : '#dc2626'; }
}
