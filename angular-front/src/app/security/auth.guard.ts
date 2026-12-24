import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const roles = route.data['roles'] as string[];
  return auth.keycloak.authenticated && roles.some(role => auth.hasRole(role))
    ? true : inject(Router).createUrlTree(['/forbidden']);
};
