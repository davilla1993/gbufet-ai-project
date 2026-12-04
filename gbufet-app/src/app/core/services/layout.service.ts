import { Injectable, inject, signal } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs';

/**
 * État de la mise en page partagé entre l'en-tête et la barre latérale.
 * Sous 1024 px, la barre latérale devient un tiroir : l'en-tête l'ouvre, et elle se
 * referme après chaque navigation (styles dans sidebar.scss / header.scss).
 */
@Injectable({ providedIn: 'root' })
export class LayoutService {
  readonly menuOuvert = signal(false);

  constructor() {
    inject(Router).events
      .pipe(filter(e => e instanceof NavigationEnd))
      .subscribe(() => this.menuOuvert.set(false));
  }

  basculerMenu(): void { this.menuOuvert.update(v => !v); }
  fermerMenu(): void   { this.menuOuvert.set(false); }
}
