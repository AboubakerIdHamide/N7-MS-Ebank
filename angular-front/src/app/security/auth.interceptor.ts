import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  if (new URL(request.url, window.location.origin).origin !== 'http://localhost:9999') {
    return next(request);
  }
  return from(auth.keycloak.updateToken(30)).pipe(switchMap(() => next(request.clone({
    setHeaders: { Authorization: `Bearer ${auth.keycloak.token}` }
  }))));
};
