import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, of } from 'rxjs';
import { map, switchMap } from 'rxjs/operators';
import { LigneBudgetaireDTO } from '../models/ligne-budgetaire.model';
import { NomenclatureDTO } from '../models/nomenclature.model';
import { LigneBudgetaireService } from './ligne-budgetaire.service';
import { NomenclatureService } from './nomenclature.service';
import { STATUT_SOUMIS_POUR_ETUDE } from '../components/elaboration/etat-comite-regles';

/** Données de l'état pour le comité de direction : lignes soumises pour étude et leur nomenclature. */
export interface DonneesEtatComite {
  lignes: LigneBudgetaireDTO[];
  nomenclatures: NomenclatureDTO[];
}

/**
 * Charge, sans les filtres de l'écran, les lignes « Soumis pour étude » de toutes les directions
 * visibles par l'utilisateur, et la nomenclature de leurs versions (libellés des articles et paragraphes).
 */
@Injectable({ providedIn: 'root' })
export class EtatComiteService {
  private readonly ligneService = inject(LigneBudgetaireService);
  private readonly nomenclatureService = inject(NomenclatureService);

  charger(exercicePublicId: string): Observable<DonneesEtatComite> {
    return this.ligneService.getByExercice(exercicePublicId, 0, 5000).pipe(
      map(page => page.content.filter(l => l.statut.code === STATUT_SOUMIS_POUR_ETUDE)),
      switchMap(lignes => {
        const versions = [...new Set(lignes.map(l => l.nomenclature.versionPublicId).filter((v): v is string => !!v))];
        if (versions.length === 0) return of({ lignes, nomenclatures: [] });
        return forkJoin(versions.map(v => this.nomenclatureService.getByVersion(v))).pipe(
          map(listes => ({ lignes, nomenclatures: listes.flat() }))
        );
      })
    );
  }
}
