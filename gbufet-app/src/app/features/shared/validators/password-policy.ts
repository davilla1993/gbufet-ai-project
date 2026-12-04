/**
 * Règle de mot de passe — miroir de `PasswordPolicy.java` (backend), qui reste la référence :
 * ce contrôle ne sert qu'à guider la saisie.
 */
export const PASSWORD_MIN_LENGTH = 8;
export const PASSWORD_MAX_LENGTH = 25;

// String.raw : sans lui, `\d` serait lu comme la lettre « d » dans le gabarit.
export const PASSWORD_PATTERN = new RegExp(
  String.raw`^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{${PASSWORD_MIN_LENGTH},${PASSWORD_MAX_LENGTH}}$`
);

export interface PasswordCriteria {
  minLength: boolean;
  upper:     boolean;
  lower:     boolean;
  digit:     boolean;
  special:   boolean;
}

export interface PasswordStrength {
  label: 'Faible' | 'Moyen' | 'Fort';
  color: string;
  pct:   string;
}

export function isPasswordCompliant(password: string): boolean {
  return PASSWORD_PATTERN.test(password);
}

export function checkPasswordCriteria(password: string): PasswordCriteria {
  return {
    minLength: password.length >= PASSWORD_MIN_LENGTH,
    upper:     /[A-Z]/.test(password),
    lower:     /[a-z]/.test(password),
    digit:     /\d/.test(password),
    special:   /[^A-Za-z0-9]/.test(password),
  };
}

export function passwordStrength(criteria: PasswordCriteria): PasswordStrength {
  const values = Object.values(criteria);
  const score  = values.filter(Boolean).length;
  const pct    = `${(score / values.length) * 100}%`;
  // Couleurs du thème (jetons de styles.scss)
  if (score <= 2) return { label: 'Faible', color: 'var(--danger)', pct };
  if (score <= 4) return { label: 'Moyen',  color: 'var(--warning)', pct };
  return { label: 'Fort', color: 'var(--success)', pct };
}
