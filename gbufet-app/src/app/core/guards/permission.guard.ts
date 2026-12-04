import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../../features/auth/services/auth.service';
import { ToastService } from '../services/toast.service';

export const permissionGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router      = inject(Router);

  // Récupérer la permission requise depuis les données de la route
  const requiredPermission = route.data['permission'] as string;

  if (!requiredPermission) {
    return true; // Pas de permission requise, on laisse passer (déjà couvert par authGuard)
  }

  if (authService.hasPermission(requiredPermission)) {
    return true;
  }

  // Refus : on explique avant de renvoyer au tableau de bord (sinon la redirection paraît arbitraire)
  const plusieursProfils = (authService.currentUser()?.profilsDisponibles?.length ?? 0) > 1;
  inject(ToastService).show(
    "Vous n'avez pas accès à cette page avec votre profil actif."
      + (plusieursProfils ? ' Vous pouvez changer de profil depuis le menu de votre compte.' : ''),
    'warning'
  );
  return router.createUrlTree(['/dashboard']);
};
