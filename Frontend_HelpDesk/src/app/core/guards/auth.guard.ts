import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

/** Renvoie à la connexion si aucune session de démonstration n'est active. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.session() ? true : router.createUrlTree(['/login']);
};

/** Réserve la gestion des utilisateurs aux administrateurs de la session. */
export const adminGuard: CanActivateFn = () => {
  const session = inject(AuthService).session();
  const router = inject(Router);
  if (!session) return router.createUrlTree(['/login']);
  return session.role === 'ADMINISTRATEUR' ? true : router.createUrlTree(['/dashboard']);
};
