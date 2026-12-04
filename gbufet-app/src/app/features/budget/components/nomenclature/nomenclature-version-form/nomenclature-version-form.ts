import { Component, OnInit, input, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NomenclatureVersionDTO } from '../../../models/nomenclature-version.model';
import { codeCopie, libelleCopie } from '../nomenclature-regles';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../../shared/directives/champ-invalide';

/**
 * Fenêtre de création d'une version de nomenclature, ou de duplication d'une version source
 * (code et libellé pré-remplis). L'écran reçoit la valeur validée.
 */
@Component({
  selector: 'app-nomenclature-version-form',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, ReactiveFormsModule],
  templateUrl: './nomenclature-version-form.html',
  styleUrl: './nomenclature-version-form.scss'
})
export class NomenclatureVersionFormComponent implements OnInit {
  /** Version dupliquée ; null en création. */
  source = input<NomenclatureVersionDTO | null>(null);

  enregistrer = output<Partial<NomenclatureVersionDTO>>();
  annuler = output<void>();

  form = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    libelle: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.minLength(3)] })
  });

  ngOnInit() {
    const source = this.source();
    if (source) {
      this.form.patchValue({ code: codeCopie(source), libelle: libelleCopie(source) });
    }
  }

  save() {
    if (this.form.invalid) return;
    this.enregistrer.emit(this.form.getRawValue());
  }
}
