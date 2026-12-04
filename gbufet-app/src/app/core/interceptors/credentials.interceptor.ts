import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../../environments/environment';

/**
 * Joint le cookie HttpOnly du JWT aux appels de l'API.
 * Nécessaire en développement (frontend sur :4200, API sur :8082) ; sans effet si les deux partagent l'adresse.
 */
export const credentialsInterceptor: HttpInterceptorFn = (req, next) =>
  next(req.url.startsWith(environment.apiUrl) ? req.clone({ withCredentials: true }) : req);
