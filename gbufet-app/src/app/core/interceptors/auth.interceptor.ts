import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../../features/auth/services/auth.service';
import { ToastService } from '../services/toast.service';
import { ERROR_CODES } from '../../features/shared/models/error-codes';

const isPasswordChangeRequired = (error: HttpErrorResponse): boolean =>
  error.error?.code === ERROR_CODES.PASSWORD_CHANGE_REQUIRED;

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const toast       = inject(ToastService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      switch (error.status) {
        case 401:
          // Session coupée côté serveur (mot de passe ou rôle modifié, compte désactivé, déconnexion)
          // Non connecté (identifiants faux, restauration de session au chargement) : l'appelant gère.
          if (authService.isAuthenticated()) {
            toast.show('Votre session a pris fin. Veuillez vous reconnecter.', 'warning');
            authService.clearSession();
          }
          break;

        case 403:
          if (isPasswordChangeRequired(error)) {
            authService.requirePasswordChange();
            break;
          }
          // Message du serveur quand il précise le refus (direction, étape du circuit…)
          toast.show(
            error.error?.message ||
            'Accès refusé — vous n\'avez pas la permission d\'effectuer cette action. ' +
            'Contactez votre administrateur pour obtenir les droits nécessaires.',
            'error',
            8000
          );
          break;

        case 404:
          // Silencieux — géré localement par chaque composant
          break;

        case 500:
        case 502:
        case 503: {
          // Référence de la requête (logs du serveur) : à communiquer au support
          const ref = error.error?.requestId ?? error.headers?.get('X-Request-Id');
          toast.show(
            'Erreur serveur inattendue. Veuillez réessayer ou contacter le support'
              + (ref ? ` (référence : ${ref}).` : '.'),
            'error',
            ref ? 12000 : 6000
          );
          break;
        }
      }

      return throwError(() => error);
    })
  );
};
