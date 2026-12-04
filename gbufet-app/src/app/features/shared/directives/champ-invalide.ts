import { Directive, ElementRef, inject } from '@angular/core';
import { FormGroupDirective, NgControl } from '@angular/forms';

/**
 * Expose l'état d'erreur d'un champ de formulaire réactif aux lecteurs d'écran :
 * aria-invalid="true" dès que le champ est invalide et a été touché ou modifié
 * (le même moment où le message .field-error s'affiche).
 */
@Directive({
  selector: '[formControlName],[formControl]',
  standalone: true,
  host: { '[attr.aria-invalid]': 'invalide()' },
})
export class ChampInvalideDirective {
  private readonly controle = inject(NgControl, { self: true, optional: true });

  invalide(): 'true' | null {
    const c = this.controle;
    return c && c.invalid && (c.touched || c.dirty) ? 'true' : null;
  }
}

/**
 * À l'envoi d'un formulaire invalide : tous les champs passent « touchés » (leurs messages
 * d'erreur s'affichent) et le focus va au premier champ en erreur.
 */
@Directive({
  selector: 'form[formGroup]',
  standalone: true,
  host: { '(submit)': 'surEnvoi()' },
})
export class PremierChampInvalideDirective {
  private readonly formulaire = inject(FormGroupDirective);
  private readonly hote = inject<ElementRef<HTMLFormElement>>(ElementRef);

  surEnvoi(): void {
    const form = this.formulaire.form;
    if (form.valid) return;
    form.markAllAsTouched();
    // après le rendu des aria-invalid
    setTimeout(() => this.hote.nativeElement.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
  }
}
