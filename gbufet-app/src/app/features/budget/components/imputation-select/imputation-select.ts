import { Component, forwardRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ControlValueAccessor, FormControl, NG_VALUE_ACCESSOR, ReactiveFormsModule } from '@angular/forms';
import { forkJoin, map, switchMap } from 'rxjs';
import { NomenclatureDTO } from '../../models/nomenclature.model';
import { NomenclatureService } from '../../services/nomenclature.service';
import { SearchSelectComponent } from '../../../shared/components/search-select/search-select';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';

/**
 * Imputation budgétaire en cascade Article → Paragraphe → Ligne (version active de la nomenclature).
 * Liée à un FormControl dont la valeur est l'identifiant de la ligne (niveau 3) ; une valeur reçue
 * (modification d'une ligne existante) repositionne l'article et le paragraphe correspondants.
 */
@Component({
  selector: 'app-imputation-select',
  standalone: true,
  imports: [ChampInvalideDirective, ReactiveFormsModule, SearchSelectComponent],
  templateUrl: './imputation-select.html',
  styles: [':host { display: block; } .imputation { display: flex; flex-direction: column; gap: 8px; }'],
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => ImputationSelectComponent), multi: true }]
})
export class ImputationSelectComponent implements ControlValueAccessor {
  private readonly nomenclatureService = inject(NomenclatureService);

  invalid = input(false);
  /** Ligne de nomenclature choisie (null quand l'imputation est effacée). */
  selectedItem = output<NomenclatureDTO | null>();

  articles    = signal<NomenclatureDTO[]>([]);
  paragraphes = signal<NomenclatureDTO[]>([]);
  lignes      = signal<NomenclatureDTO[]>([]);

  readonly articleCtrl    = new FormControl('', { nonNullable: true });
  readonly paragrapheCtrl = new FormControl({ value: '', disabled: true }, { nonNullable: true });
  readonly ligneCtrl      = new FormControl({ value: '', disabled: true }, { nonNullable: true });

  readonly nomId    = (n: NomenclatureDTO) => n.publicId!;
  readonly nomLabel = (n: NomenclatureDTO) => `${n.code} - ${n.libelle}`;

  private onChange: (v: string) => void = () => {};
  private onTouched: () => void = () => {};
  private disabled = false;

  constructor() {
    this.nomenclatureService.getByActiveVersionAndNiveau(1).subscribe(data => this.articles.set(data));
    this.ligneCtrl.valueChanges.pipe(takeUntilDestroyed()).subscribe(id => {
      this.onChange(id);
      this.onTouched();
      this.selectedItem.emit(this.lignes().find(l => l.publicId === id) ?? null);
    });
  }

  writeValue(id: string | null): void {
    if (!id) {
      this.ligneCtrl.setValue('', { emitEvent: false });
    } else if (id !== this.ligneCtrl.value) {
      this.positionner(id);
    }
  }
  registerOnChange(fn: (v: string) => void): void { this.onChange = fn; }
  registerOnTouched(fn: () => void): void { this.onTouched = fn; }
  setDisabledState(d: boolean): void {
    this.disabled = d;
    for (const c of [this.articleCtrl, this.paragrapheCtrl, this.ligneCtrl]) {
      d ? c.disable({ emitEvent: false }) : c.enable({ emitEvent: false });
    }
    if (!d) this.majActivation();
  }

  onArticleChange(): void {
    const articleId = this.articleCtrl.value;
    this.paragrapheCtrl.setValue('', { emitEvent: false });
    this.paragraphes.set([]);
    this.viderLigne();
    if (articleId) {
      this.nomenclatureService.getChildren(articleId).subscribe(data => this.paragraphes.set(data));
    }
    this.majActivation();
  }

  onParagrapheChange(): void {
    const paragrapheId = this.paragrapheCtrl.value;
    this.viderLigne();
    this.majActivation();
    if (paragrapheId) {
      this.nomenclatureService.getChildren(paragrapheId).subscribe(data => {
        this.lignes.set(data);
        if (data.length === 1) this.ligneCtrl.setValue(data[0].publicId!);
      });
    }
  }

  /** Repositionne la cascade sur une ligne existante : ligne → paragraphe → article. */
  private positionner(ligneId: string): void {
    this.nomenclatureService.getOne(ligneId).pipe(
      switchMap(ligne => this.nomenclatureService.getOne(ligne.parentPublicId!).pipe(
        switchMap(paragraphe => forkJoin({
          paragraphes: this.nomenclatureService.getChildren(paragraphe.parentPublicId!),
          lignes: this.nomenclatureService.getChildren(paragraphe.publicId!)
        }).pipe(map(listes => ({ ligne, paragraphe, ...listes }))))))
    ).subscribe(({ ligne, paragraphe, paragraphes, lignes }) => {
      this.paragraphes.set(paragraphes);
      this.lignes.set(lignes);
      this.articleCtrl.setValue(paragraphe.parentPublicId!, { emitEvent: false });
      this.paragrapheCtrl.setValue(paragraphe.publicId!, { emitEvent: false });
      this.ligneCtrl.setValue(ligne.publicId!, { emitEvent: false });
      this.majActivation();
    });
  }

  private viderLigne(): void {
    this.lignes.set([]);
    if (this.ligneCtrl.value) this.ligneCtrl.setValue('');
  }

  private majActivation(): void {
    if (this.disabled) return;
    this.articleCtrl.value ? this.paragrapheCtrl.enable({ emitEvent: false }) : this.paragrapheCtrl.disable({ emitEvent: false });
    this.paragrapheCtrl.value ? this.ligneCtrl.enable({ emitEvent: false }) : this.ligneCtrl.disable({ emitEvent: false });
  }
}
