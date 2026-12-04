import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { TitleStrategy, provideRouter } from '@angular/router';
import { TitrePageStrategy } from './core/services/titre-page.strategy';
import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { credentialsInterceptor } from './core/interceptors/credentials.interceptor';
import { AuthService } from './features/auth/services/auth.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withInterceptors([credentialsInterceptor, authInterceptor])),
    // Session restaurée (GET /auth/me) avant le premier routage : les guards savent qui est connecté.
    provideAppInitializer(() => inject(AuthService).restoreSession()),
    provideRouter(routes),
    // Titre de l'onglet : « ‹page› - SYGEFE »
    { provide: TitleStrategy, useClass: TitrePageStrategy }
  ]
};
