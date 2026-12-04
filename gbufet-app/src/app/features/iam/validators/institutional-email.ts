import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/**
 * Règle d'adresse email des comptes — miroir de `InstitutionalEmailPolicy.java` (backend),
 * qui reste la référence : ce contrôle ne sert qu'à guider la saisie.
 * L'écran ne fait saisir que la partie avant le @ ; le domaine est ajouté à l'enregistrement.
 */
export const INSTITUTIONAL_EMAIL_DOMAIN = 'tresorpublic.gouv.tg';

const SUFFIXE = '@' + INSTITUTIONAL_EMAIL_DOMAIN;
const PARTIE_LOCALE_PATTERN = /^[A-Za-z0-9_%+-]+(?:\.[A-Za-z0-9_%+-]+)*$/;

/** Partie avant le @ ; une adresse institutionnelle collée en entier est ramenée à cette partie. */
export function partieLocaleEmail(value: string | null | undefined): string {
  const saisie = (value ?? '').trim();
  return saisie.toLowerCase().endsWith(SUFFIXE) ? saisie.slice(0, -SUFFIXE.length) : saisie;
}

/** Adresse complète envoyée au serveur : partie locale + domaine du Trésor public. */
export function emailInstitutionnel(value: string | null | undefined): string {
  return partieLocaleEmail(value) + SUFFIXE;
}

/** Partie avant le @ valide (lettres, chiffres, . _ % + -), sans autre domaine. */
export function institutionalEmailValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const partieLocale = partieLocaleEmail(control.value);
    if (!partieLocale) return null; // laissé à Validators.required
    return PARTIE_LOCALE_PATTERN.test(partieLocale) ? null : { institutionalEmail: true };
  };
}
