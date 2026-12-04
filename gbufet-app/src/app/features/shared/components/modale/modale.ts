import { AfterViewInit, Directive, ElementRef, OnDestroy, inject, input, output } from '@angular/core';

let compteur = 0;

/**
 * Fenêtre modale commune, posée sur un élément <dialog> natif (ouvert par showModal) :
 * - le reste de la page est inerte : le focus clavier reste dans la fenêtre ;
 * - Échap demande la fermeture (sauf pendant un envoi : `occupee`) ;
 * - le clic sur le fond ne ferme que si `fermableParFond` (jamais pour une saisie : motif, formulaire) ;
 * - à la fermeture, le focus revient à l'élément qui avait ouvert la fenêtre.
 *
 * Directive (et non composant) : le <dialog> reste dans le gabarit de l'écran, qui garde
 * ses classes et ses largeurs (.modal-dialog, .modal-sm, styles locaux). Le parent garde
 * l'état d'ouverture (`@if`). Le premier titre (.modal-title, h2, h3) sert de nom accessible.
 *
 *   @if (showReject()) {
 *     <dialog appModale class="modal-dialog" (fermer)="cancelReject()" [occupee]="rejecting()">
 *       <div class="card"> … </div>
 *     </dialog>
 *   }
 */
@Directive({
  selector: 'dialog[appModale]',
  standalone: true,
  host: {
    '[attr.role]': 'role()',
    '(cancel)': 'surEchap($event)',
    '(click)': 'surClic($event)',
  },
})
export class ModaleDirective implements AfterViewInit, OnDestroy {
  private readonly hote = inject<ElementRef<HTMLDialogElement>>(ElementRef);

  /** `alertdialog` pour une confirmation qui demande une décision. */
  role = input<'dialog' | 'alertdialog'>('dialog');
  /** Fermeture par clic sur le fond : seulement pour les fenêtres sans saisie. */
  fermableParFond = input(false);
  /** Envoi en cours : Échap et le clic sur le fond sont sans effet. */
  occupee = input(false);

  fermer = output<void>();

  private declencheur: HTMLElement | null = null;

  ngAfterViewInit(): void {
    const dialog = this.hote.nativeElement;
    this.declencheur = document.activeElement as HTMLElement | null;

    const titre = dialog.querySelector<HTMLElement>('.modal-title, h2, h3');
    if (titre) {
      titre.id ||= `modale-titre-${++compteur}`;
      dialog.setAttribute('aria-labelledby', titre.id);
    }

    dialog.showModal();
    // Focus initial : [autofocus], sinon le premier champ, sinon le bouton le moins engageant du pied
    const cible = dialog.querySelector<HTMLElement>('[autofocus]')
      ?? dialog.querySelector<HTMLElement>('input:not([type=hidden]):not([disabled]), textarea, select')
      ?? dialog.querySelector<HTMLElement>('.modal-footer .btn-ghost, .modal-footer .btn-outline')
      ?? dialog.querySelector<HTMLElement>('button');
    cible?.focus();
  }

  ngOnDestroy(): void {
    const dialog = this.hote.nativeElement;
    if (dialog.open) dialog.close();
    if (this.declencheur?.isConnected) this.declencheur.focus();
  }

  surEchap(event: Event): void {
    event.preventDefault(); // le parent décide (il retire la fenêtre via son @if)
    if (!this.occupee()) this.fermer.emit();
  }

  /** Un clic sur le fond atteint le <dialog> lui-même (le contenu est dans ses enfants). */
  surClic(event: MouseEvent): void {
    if (event.target === this.hote.nativeElement && this.fermableParFond() && !this.occupee()) {
      this.fermer.emit();
    }
  }
}
