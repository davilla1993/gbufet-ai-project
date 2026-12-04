import { Injectable, inject } from '@angular/core';
import { Observable, concatMap, from, of, toArray } from 'rxjs';
import { ApiService } from '../../shared/services/api.service';
import { ChangementsPieces, PieceAJoindre, PieceJustificativeDTO } from '../models/piece-justificative.model';

/** Fichiers des pièces justificatives d'une liquidation : liste, envoi (remplace), téléchargement, retrait. */
@Injectable({ providedIn: 'root' })
export class PieceJustificativeService {
  private readonly api = inject(ApiService);

  lister(liquidationId: string): Observable<PieceJustificativeDTO[]> {
    return this.api.get<PieceJustificativeDTO[]>(this.chemin(liquidationId));
  }

  ajouter(liquidationId: string, piece: PieceAJoindre): Observable<PieceJustificativeDTO> {
    const formulaire = new FormData();
    formulaire.append('type', piece.type);
    formulaire.append('fichier', piece.fichier, piece.fichier.name);
    return this.api.envoyerFormulaire<PieceJustificativeDTO>(this.chemin(liquidationId), formulaire);
  }

  /**
   * Applique les changements de fichiers d'une liquidation enregistrée : retraits, puis envois, l'un
   * après l'autre ; s'arrête au premier refus.
   */
  appliquer(liquidationId: string, changements: ChangementsPieces): Observable<unknown> {
    const operations: Observable<unknown>[] = [
      ...changements.retirer.map(id => this.retirer(liquidationId, id)),
      ...changements.envoyer.map(p => this.ajouter(liquidationId, p)),
    ];
    if (operations.length === 0) return of(null);
    return from(operations).pipe(concatMap(op => op), toArray());
  }

  telecharger(liquidationId: string, pieceId: string): Observable<Blob> {
    return this.api.getFichier(`${this.chemin(liquidationId)}/${encodeURIComponent(pieceId)}/fichier`);
  }

  retirer(liquidationId: string, pieceId: string): Observable<void> {
    return this.api.delete<void>(`${this.chemin(liquidationId)}/${encodeURIComponent(pieceId)}`);
  }

  private chemin(liquidationId: string): string {
    return `/liquidations/${encodeURIComponent(liquidationId)}/pieces`;
  }
}
