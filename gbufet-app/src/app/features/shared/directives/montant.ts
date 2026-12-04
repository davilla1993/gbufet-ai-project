import { Directive, ElementRef, forwardRef, inject } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

/** Séparateur de milliers affiché dans le champ : espace insécable, comme les montants des tableaux. */
const SEPARATEUR = ' ';
/** 15 chiffres : au-delà, un nombre JavaScript n'est plus exact. */
const CHIFFRES_MAX = 15;

/** Chiffres d'une saisie, sans zéros de tête (« 0012 a 500 » → « 12500 »). */
export function chiffresMontant(saisie: string): string {
  return saisie.replace(/\D/g, '').slice(0, CHIFFRES_MAX).replace(/^0+(?=\d)/, '');
}

/** Chiffres regroupés par milliers (« 1500000 » → « 1 500 000 »). */
export function grouperMilliers(chiffres: string): string {
  return chiffres.replace(/\B(?=(\d{3})+(?!\d))/g, SEPARATEUR);
}

/**
 * Champ de montant en FCFA (entier) : les milliers sont séparés pendant la frappe (« 1 500 000 »),
 * le formulaire reçoit un nombre (ou `null` si le champ est vide).
 *
 * À poser sur un `<input type="text">` lié à un contrôle de formulaire réactif :
 * `<input type="text" appMontant formControlName="montant">`.
 */
@Directive({
  selector: 'input[appMontant]',
  standalone: true,
  host: {
    inputmode: 'numeric',
    autocomplete: 'off',
    '(input)': 'surSaisie()',
    '(blur)': 'surSortie()',
  },
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => MontantDirective), multi: true }],
})
export class MontantDirective implements ControlValueAccessor {
  private readonly champ = inject<ElementRef<HTMLInputElement>>(ElementRef).nativeElement;
  /** Dernier texte affiché : sert à reconnaître le « 0 » d'une valeur par défaut. */
  private affiche = '';
  private propager: (valeur: number | null) => void = () => {};
  private toucher: () => void = () => {};

  writeValue(valeur: number | string | null | undefined): void {
    const vide = valeur === null || valeur === undefined || valeur === '';
    this.affiche = vide ? '' : grouperMilliers(chiffresMontant(String(Math.trunc(Number(valeur) || 0))));
    this.champ.value = this.affiche;
  }

  registerOnChange(fn: (valeur: number | null) => void): void { this.propager = fn; }
  registerOnTouched(fn: () => void): void { this.toucher = fn; }
  setDisabledState(desactive: boolean): void { this.champ.disabled = desactive; }

  surSaisie(): void {
    let brut = this.champ.value;
    const curseur = this.champ.selectionStart ?? brut.length;
    // Champ à « 0 » (valeur par défaut) : la frappe le remplace. Tapé devant ce zéro, « 2750000 » donnerait
    // sinon « 27 500 000 », dix fois le montant voulu.
    if (this.affiche === '0' && brut.length > 1 && curseur < brut.length && brut.endsWith('0')) {
      brut = brut.slice(0, -1);
    }
    // Le curseur reste après le même chiffre, quel que soit le nombre de séparateurs ajoutés ou retirés.
    const chiffresAvant = brut.slice(0, curseur).replace(/\D/g, '').length;

    const chiffres = chiffresMontant(brut);
    const affiche = grouperMilliers(chiffres);
    this.champ.value = affiche;
    this.affiche = affiche;

    let position = 0;
    for (let vus = 0; position < affiche.length && vus < chiffresAvant; position++) {
      if (affiche[position] !== SEPARATEUR) vus++;
    }
    this.champ.setSelectionRange(position, position);

    this.propager(chiffres === '' ? null : Number(chiffres));
  }

  surSortie(): void { this.toucher(); }
}
