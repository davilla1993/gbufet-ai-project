import { Component, computed, inject } from '@angular/core';
import { RouterOutlet, Router, NavigationEnd } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs/operators';
import { SidebarComponent } from './components/layout/sidebar';
import { HeaderComponent } from './components/layout/header';
import { ToastComponent } from './core/components/toast/toast.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent, HeaderComponent, ToastComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private router = inject(Router);

  private currentUrl = toSignal(
    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      map(e => (e as NavigationEnd).urlAfterRedirects),
      startWith(this.router.url)
    )
  );

  isLoginPage = computed(() => {
    const url = this.currentUrl() ?? '';
    return url.startsWith('/login') || url.startsWith('/auth/');
  });

  /**
   * Lien d'évitement : place le focus sur le contenu principal sans changer d'URL
   * (un simple href="#contenu" serait résolu par rapport au <base href> et quitterait la page).
   */
  allerAuContenu(event: Event): void {
    event.preventDefault();
    document.getElementById('contenu')?.focus();
  }
}
