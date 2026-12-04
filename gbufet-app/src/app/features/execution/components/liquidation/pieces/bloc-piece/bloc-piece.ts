import { Component, ElementRef, input, output, signal, viewChild } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import {
  DefinitionPiece, PIECE_ACCEPT, PieceJustificativeDTO, formatTaille, motifRefusPiece
} from '../../../../models/piece-justificative.model';

/**
 * Une pièce justificative : son numéro et son fichier, tous deux facultatifs. Composant d'affichage :
 * il contrôle le fichier choisi (format, taille) et signale les actions ; l'état appartient au parent.
 */
@Component({
  selector: 'app-bloc-piece',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './bloc-piece.html',
  styleUrl: './bloc-piece.scss'
})
export class BlocPieceComponent {
  piece = input.required<DefinitionPiece>();
  /** Préfixe des identifiants, unique dans la page. */
  idPrefixe = input.required<string>();
  /** Champ du numéro en modification ; absent en lecture. */
  controleNumero = input<FormControl<string | null> | null>(null);
  /** Numéro affiché en lecture. */
  numeroLecture = input<string | undefined>(undefined);
  /** Fichier enregistré (à télécharger). */
  fichierEnregistre = input<PieceJustificativeDTO | null>(null);
  /** Fichier choisi, envoyé à l'enregistrement de la liquidation. */
  fichierEnAttente = input<File | null>(null);

  fichierChoisi = output<File>();
  retirerFichier = output<void>();
  retirerPiece = output<void>();
  telecharger = output<PieceJustificativeDTO>();

  readonly accept = PIECE_ACCEPT;
  readonly formatTaille = formatTaille;
  erreur = signal('');

  private readonly champFichier = viewChild<ElementRef<HTMLInputElement>>('champFichier');

  get modifiable(): boolean {
    return this.controleNumero() !== null;
  }

  ouvrirChoix(): void {
    this.champFichier()?.nativeElement.click();
  }

  surChoix(event: Event): void {
    const champ = event.target as HTMLInputElement;
    const fichier = champ.files?.[0];
    champ.value = '';
    if (!fichier) return;
    const motif = motifRefusPiece(fichier);
    this.erreur.set(motif ?? '');
    if (!motif) this.fichierChoisi.emit(fichier);
  }
}
