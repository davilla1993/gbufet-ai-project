/** Pièce justificative d'une liquidation : un fichier rattaché à l'une des quatre pièces. */
export type TypePiece = 'BON_COMMANDE' | 'BON_LIVRAISON' | 'FACTURE' | 'AUTRE';

export interface PieceJustificativeDTO {
  publicId: string;
  typePiece: TypePiece;
  typeLibelle: string;
  nomFichier: string;
  typeMime: string;
  taille: number;
  ajouteePar?: string;
  ajouteeLe?: string;
}

/** Fichier choisi pour une pièce, envoyé à l'enregistrement de la liquidation. */
export interface PieceAJoindre {
  type: TypePiece;
  fichier: File;
}

/** Changements de fichiers à appliquer après l'enregistrement de la liquidation. */
export interface ChangementsPieces {
  /** Nouveaux fichiers ; un fichier envoyé remplace celui de sa pièce. */
  envoyer: PieceAJoindre[];
  /** Identifiants des fichiers à retirer. */
  retirer: string[];
}

/** Champ de la liquidation qui porte le numéro de la pièce. */
export type ChampNumeroPiece = 'numeroBonCommande' | 'numeroBonLivraison' | 'numeroFacture' | 'autrePiece';

export interface DefinitionPiece {
  valeur: TypePiece;
  libelle: string;
  champNumero: ChampNumeroPiece;
  libelleNumero: string;
  exempleNumero: string;
}

/** Les quatre pièces, dans l'ordre métier. Une pièce : un numéro et un fichier, tous deux facultatifs. */
export const TYPES_PIECE: DefinitionPiece[] = [
  { valeur: 'BON_COMMANDE',  libelle: 'Bon de commande',  champNumero: 'numeroBonCommande',  libelleNumero: 'N° bon de commande',  exempleNumero: 'BC-2026-XXXX' },
  { valeur: 'BON_LIVRAISON', libelle: 'Bon de livraison', champNumero: 'numeroBonLivraison', libelleNumero: 'N° bon de livraison', exempleNumero: 'BL-2026-XXXX' },
  { valeur: 'FACTURE',       libelle: 'Facture',          champNumero: 'numeroFacture',      libelleNumero: 'N° facture',          exempleNumero: 'FAC-2026-XXXX' },
  { valeur: 'AUTRE',         libelle: 'Autre pièce',      champNumero: 'autrePiece',         libelleNumero: 'Référence',           exempleNumero: 'Ex : REÇU N°2353463465' },
];

/*
 * Limites reprises du serveur (app.pieces.*), qui fait foi et contrôle aussi le contenu réel du
 * fichier. Ici, elles évitent seulement un envoi voué au refus.
 */
export const PIECE_TAILLE_MAX = 5 * 1024 * 1024;
const EXTENSIONS_ACCEPTEES = ['.pdf', '.jpg', '.jpeg', '.png'];
/** Valeur de l'attribut `accept` du champ fichier. */
export const PIECE_ACCEPT = EXTENSIONS_ACCEPTEES.join(',');

/** Motif de refus d'un fichier avant envoi, ou null s'il peut être envoyé. */
export function motifRefusPiece(fichier: File): string | null {
  const nom = fichier.name.toLowerCase();
  if (!EXTENSIONS_ACCEPTEES.some(ext => nom.endsWith(ext))) {
    return 'Format refusé : seuls les fichiers PDF, JPEG et PNG sont acceptés.';
  }
  if (fichier.size === 0) return 'Le fichier est vide.';
  if (fichier.size > PIECE_TAILLE_MAX) return 'Fichier trop volumineux : 5 Mo au plus.';
  return null;
}

/** Taille lisible : « 840 Ko », « 2,4 Mo ». */
export function formatTaille(octets: number): string {
  if (octets < 1024 * 1024) return `${Math.max(1, Math.round(octets / 1024))} Ko`;
  return `${(octets / (1024 * 1024)).toLocaleString('fr-FR', { maximumFractionDigits: 1 })} Mo`;
}
