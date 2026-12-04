import { Component, OnInit, input, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NomenclatureDTO } from '../../../models/nomenclature.model';
import { exempleCode, titreFormulaire } from '../nomenclature-regles';
import { ModaleDirective } from '../../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../../shared/directives/champ-invalide';

/**
 * Fenêtre de saisie d'un élément de nomenclature (article, paragraphe ou ligne) : création sous un parent
 * ou modification. Le formulaire est construit à l'ouverture ; l'écran reçoit la valeur validée.
 */
@Component({
  selector: 'app-nomenclature-element-form',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, ModaleDirective, ReactiveFormsModule],
  templateUrl: './nomenclature-element-form.html',
  styleUrl: './nomenclature-element-form.scss'
})
export class NomenclatureElementFormComponent implements OnInit {
  /** Élément modifié ; null en création. */
  element = input<NomenclatureDTO | null>(null);
  niveau = input(1);
  parentPublicId = input('');
  versionPublicId = input('');
  /** Parent affiché en information (création ou modification d'un élément rattaché). */
  parent = input<NomenclatureDTO | undefined>(undefined);
  saveError = input('');

  enregistrer = output<Partial<NomenclatureDTO>>();
  annuler = output<void>();

  form = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(20)] }),
    libelle: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.minLength(3)] }),
    niveau: new FormControl(1, { nonNullable: true }),
    parentPublicId: new FormControl<string | undefined>('', { nonNullable: true }),
    versionPublicId: new FormControl<string | undefined>('', { nonNullable: true })
  });

  readonly titreFormulaire = titreFormulaire;
  readonly exempleCode = exempleCode;

  ngOnInit() {
    const element = this.element();
    if (element) {
      this.form.patchValue({
        code: element.code,
        libelle: element.libelle,
        niveau: element.niveau,
        parentPublicId: element.parentPublicId,
        versionPublicId: element.versionPublicId
      });
    } else {
      this.form.patchValue({
        niveau: this.niveau(),
        parentPublicId: this.parentPublicId(),
        versionPublicId: this.versionPublicId()
      });
    }
  }

  save() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enregistrer.emit(this.form.getRawValue());
  }
}
