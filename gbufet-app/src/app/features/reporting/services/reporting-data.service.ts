import { Injectable, inject } from '@angular/core';
import { forkJoin, Observable, of } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { ExerciceService } from '../../budget/services/exercice.service';
import { LigneBudgetaireService } from '../../budget/services/ligne-budgetaire.service';
import { NomenclatureService } from '../../budget/services/nomenclature.service';
import { NomenclatureVersionService } from '../../budget/services/nomenclature-version.service';
import { TrimestreService } from '../../budget/services/trimestre.service';
import { LiquidationService } from '../../execution/services/liquidation.service';
import { DirectionService } from '../../iam/services/direction.service';
import { NomenclatureDTO } from '../../budget/models/nomenclature.model';

/** Chargement des données de l'état d'exécution et de l'écran de reporting, à partir des services des autres domaines. */
@Injectable({ providedIn: 'root' })
export class ReportingDataService {
  private exerciceService = inject(ExerciceService);
  private ligneService = inject(LigneBudgetaireService);
  private nomenclatureService = inject(NomenclatureService);
  private nomenclatureVersionService = inject(NomenclatureVersionService);
  private liquidationService = inject(LiquidationService);
  private directionService = inject(DirectionService);
  private trimestreService = inject(TrimestreService);

  /** Exercices, directions et articles (niveau 1 de la nomenclature active). */
  loadReferentiels() {
    return forkJoin({
      exercices: this.exerciceService.getAll(0, 50),
      directions: this.directionService.getAll(),
      nom1: this.nomenclatureService.getByActiveVersionAndNiveau(1),
    });
  }

  /** Exercices, directions et versions de nomenclature. */
  loadReferentielsWithVersions() {
    return forkJoin({
      exercices: this.exerciceService.getAll(0, 50),
      directions: this.directionService.getAll(),
      versions: this.nomenclatureVersionService.getAll(),
    });
  }

  /** Toute la nomenclature de la version active ; liste vide s'il n'y en a pas. */
  loadActiveNomenclatures(): Observable<NomenclatureDTO[]> {
    return this.nomenclatureVersionService.getActive().pipe(
      switchMap(version => version?.publicId ? this.loadNomenclaturesOfVersion(version.publicId) : of([]))
    );
  }

  loadNomenclaturesOfVersion(versionPublicId: string): Observable<NomenclatureDTO[]> {
    return this.nomenclatureService.getByVersion(versionPublicId);
  }

  loadChildren(parentPublicId: string): Observable<NomenclatureDTO[]> {
    return this.nomenclatureService.getChildren(parentPublicId);
  }

  /** Lignes budgétaires, liquidations approuvées (C4A) et trimestres de l'année de l'exercice. */
  loadReportData(exerciceId: string, directionId: string | undefined, trimestre: number | undefined, annee: number | undefined) {
    return forkJoin({
      lignes: this.ligneService.getByExercice(exerciceId, 0, 5000, directionId),
      liquidations: this.liquidationService.getAll(0, 10000, exerciceId, 'C4A', directionId, trimestre),
      trimestres: annee ? this.trimestreService.getByAnnee(annee) : of([]),
    });
  }
}
