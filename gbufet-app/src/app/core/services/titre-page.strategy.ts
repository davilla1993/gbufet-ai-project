import { Injectable, inject } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { ActivatedRouteSnapshot, RouterStateSnapshot, TitleStrategy } from '@angular/router';

/**
 * Titre de l'onglet du navigateur : « ‹page› - SYGEFE ». La page est le `title` de la route,
 * sinon le dernier élément du fil d'Ariane (`data.fil`). Les onglets se distinguent et les
 * lecteurs d'écran annoncent le changement de page.
 */
@Injectable({ providedIn: 'root' })
export class TitrePageStrategy extends TitleStrategy {
  private readonly title = inject(Title);

  override updateTitle(etat: RouterStateSnapshot): void {
    let route: ActivatedRouteSnapshot = etat.root;
    while (route.firstChild) route = route.firstChild;
    const fil = route.data['fil'] as string[] | undefined;
    const page = this.buildTitle(etat) ?? fil?.[fil.length - 1];
    this.title.setTitle(page ? `${page} - SYGEFE` : 'SYGEFE');
  }
}
