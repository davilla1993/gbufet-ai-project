import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { LiquidationDTO } from '../../../../models/liquidation.model';
import { PieceJustificativeDTO, TYPES_PIECE, TypePiece } from '../../../../models/piece-justificative.model';
import { PieceJustificativeService } from '../../../../services/piece-justificative.service';
import { downloadBlob } from '../../../../../shared/utils/download';
import { BlocPieceComponent } from '../bloc-piece/bloc-piece';

/** Pièces justificatives d'une liquidation, en lecture : numéros et fichiers à télécharger. */
@Component({
  selector: 'app-pieces-lecture',
  standalone: true,
  imports: [BlocPieceComponent],
  templateUrl: './pieces-lecture.html',
  styleUrl: '../pieces-saisie/pieces-saisie.scss'
})
export class PiecesLectureComponent implements OnInit {
  private readonly service = inject(PieceJustificativeService);

  liquidation = input.required<LiquidationDTO>();

  private readonly fichiers = signal<PieceJustificativeDTO[]>([]);
  chargement = signal(true);
  erreur = signal('');

  /** Pièces renseignées : un numéro ou un fichier. */
  readonly pieces = computed(() => TYPES_PIECE.filter(p =>
    !!this.liquidation()[p.champNumero] || this.fichiers().some(f => f.typePiece === p.valeur)));

  ngOnInit(): void {
    const id = this.liquidation().publicId;
    if (!id) { this.chargement.set(false); return; }
    this.service.lister(id).subscribe({
      next: fichiers => { this.fichiers.set(fichiers); this.chargement.set(false); },
      error: () => { this.chargement.set(false); this.erreur.set('Les fichiers joints n\'ont pas pu être chargés.'); }
    });
  }

  fichier(type: TypePiece): PieceJustificativeDTO | null {
    return this.fichiers().find(f => f.typePiece === type) ?? null;
  }

  telecharger(fichier: PieceJustificativeDTO): void {
    const id = this.liquidation().publicId;
    if (!id) return;
    this.service.telecharger(id, fichier.publicId).subscribe({
      next: contenu => downloadBlob(contenu, fichier.nomFichier),
      error: () => this.erreur.set('Le fichier n\'a pas pu être téléchargé.')
    });
  }
}
