import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { AbstractControl, FormControl, FormGroup, ValidationErrors } from '@angular/forms';
import {
  ChangementsPieces, DefinitionPiece, PieceJustificativeDTO, TYPES_PIECE, TypePiece
} from '../../../../models/piece-justificative.model';
import { PieceJustificativeService } from '../../../../services/piece-justificative.service';
import { downloadBlob } from '../../../../../shared/utils/download';
import { BlocPieceComponent } from '../bloc-piece/bloc-piece';

/** Une pièce affichée a son numéro : sans lui, la pièce serait vide (espaces seuls refusés). */
function numeroObligatoire(controle: AbstractControl): ValidationErrors | null {
  return String(controle.value ?? '').trim() ? null : { numeroObligatoire: true };
}

/**
 * Pièces justificatives dans le formulaire d'une liquidation (saisie ou modification du brouillon).
 *
 * <p>Toutes les pièces sont facultatives. Seules les pièces utilisées sont affichées : l'agent en ajoute
 * une en choisissant son type. Une pièce affichée doit avoir son numéro (le formulaire est invalide sans
 * lui) ; la retirer avec ✕ lève cette exigence. Les numéros sont des champs du formulaire parent ; les fichiers choisis
 * ou retirés restent en attente jusqu'à l'enregistrement, où le parent applique {@link changements}.
 */
@Component({
  selector: 'app-pieces-saisie',
  standalone: true,
  imports: [BlocPieceComponent],
  templateUrl: './pieces-saisie.html',
  styleUrl: './pieces-saisie.scss'
})
export class PiecesSaisieComponent implements OnInit {
  private readonly service = inject(PieceJustificativeService);

  /** Formulaire de la liquidation, qui porte les champs de numéro des pièces. */
  form = input.required<FormGroup>();
  /** Liquidation enregistrée (modification) ; absent à la saisie. */
  liquidationPublicId = input<string | null>(null);

  /** Pièces affichées, dans l'ordre métier. */
  private readonly affichees = signal<Set<TypePiece>>(new Set());
  private readonly enregistres = signal<PieceJustificativeDTO[]>([]);
  private readonly enAttente = signal<Partial<Record<TypePiece, File>>>({});
  private readonly aRetirer = signal<Set<TypePiece>>(new Set());
  erreur = signal('');

  readonly piecesAffichees = computed(() => TYPES_PIECE.filter(p => this.affichees().has(p.valeur)));
  readonly piecesDisponibles = computed(() => TYPES_PIECE.filter(p => !this.affichees().has(p.valeur)));

  ngOnInit(): void {
    // Pièces déjà renseignées par leur numéro
    this.afficher(TYPES_PIECE.filter(p => !!this.controle(p).value).map(p => p.valeur));
    const id = this.liquidationPublicId();
    if (!id) return;
    this.service.lister(id).subscribe({
      next: fichiers => {
        this.enregistres.set(fichiers);
        this.afficher(fichiers.map(f => f.typePiece));
      },
      error: () => this.erreur.set('Les fichiers joints n\'ont pas pu être chargés.')
    });
  }

  controle(piece: DefinitionPiece): FormControl<string | null> {
    return this.form().get(piece.champNumero) as FormControl<string | null>;
  }

  /** Fichier enregistré encore valable (ni retiré ni remplacé). */
  fichierEnregistre(type: TypePiece): PieceJustificativeDTO | null {
    if (this.aRetirer().has(type)) return null;
    return this.enregistres().find(f => f.typePiece === type) ?? null;
  }

  fichierEnAttente(type: TypePiece): File | null {
    return this.enAttente()[type] ?? null;
  }

  ajouterPiece(valeur: string): void {
    if (!valeur) return;
    this.afficher([valeur as TypePiece]);
    // Le champ du numéro, obligatoire, reçoit le focus
    setTimeout(() => document.getElementById(`piece-${valeur}-numero`)?.focus());
  }

  choisirFichier(type: TypePiece, fichier: File): void {
    this.enAttente.update(e => ({ ...e, [type]: fichier }));
  }

  retirerFichier(type: TypePiece): void {
    if (this.fichierEnAttente(type)) {
      this.enAttente.update(e => { const copie = { ...e }; delete copie[type]; return copie; });
    } else {
      this.aRetirer.update(s => new Set(s).add(type));
    }
  }

  /** Retire la pièce entière : son numéro et son fichier. */
  retirerPiece(piece: DefinitionPiece): void {
    const controle = this.controle(piece);
    controle.removeValidators(numeroObligatoire);
    controle.setValue('');
    controle.markAsDirty();
    if (this.fichierEnAttente(piece.valeur)) this.retirerFichier(piece.valeur);
    if (this.fichierEnregistre(piece.valeur)) this.retirerFichier(piece.valeur);
    this.affichees.update(s => { const copie = new Set(s); copie.delete(piece.valeur); return copie; });
  }

  telecharger(fichier: PieceJustificativeDTO): void {
    const id = this.liquidationPublicId();
    if (!id) return;
    this.service.telecharger(id, fichier.publicId).subscribe({
      next: contenu => downloadBlob(contenu, fichier.nomFichier),
      error: () => this.erreur.set('Le fichier n\'a pas pu être téléchargé.')
    });
  }

  /**
   * Changements à appliquer une fois la liquidation enregistrée. Un fichier remplacé n'a pas besoin
   * d'être retiré : l'envoi du nouveau remplace l'ancien.
   */
  changements(): ChangementsPieces {
    const enAttente = this.enAttente();
    const envoyer = TYPES_PIECE
      .filter(p => enAttente[p.valeur])
      .map(p => ({ type: p.valeur, fichier: enAttente[p.valeur]! }));
    const retirer = this.enregistres()
      .filter(f => this.aRetirer().has(f.typePiece) && !enAttente[f.typePiece])
      .map(f => f.publicId);
    return { envoyer, retirer };
  }

  private afficher(types: TypePiece[]): void {
    if (!types.length) return;
    this.affichees.update(s => new Set([...s, ...types]));
    TYPES_PIECE.filter(p => types.includes(p.valeur)).forEach(p => {
      const controle = this.controle(p);
      controle.addValidators(numeroObligatoire);
      controle.updateValueAndValidity();
    });
  }
}
