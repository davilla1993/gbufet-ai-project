export type TypePrestataire = 'ENTREPRISE' | 'INDIVIDUEL';

export interface PrestaireDTO {
  publicId?: string;
  typePrestataire: TypePrestataire;

  // Entreprise
  denominationSociale?: string;
  formeJuridique?: string;
  identifiantFiscal?: string;

  // Individuel
  nom?: string;
  prenom?: string;
  numeroPiece?: string;
  specialite?: string;

  // Commun
  adresse: string;
  telephone: string;
  email?: string;
  active: boolean;

  // Calculé par le backend
  displayName?: string;
  // Dossier soumis rattaché : identité (type, nom, identifiant fiscal, pièce) non modifiable
  identiteVerrouillee?: boolean;
}
