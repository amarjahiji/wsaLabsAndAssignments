import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Allows the route only for the given roles, otherwise redirects to the login page. */
export function roleGuard(roles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    if (auth.token() && auth.hasRole(roles)) {
      return true;
    }
    return inject(Router).createUrlTree(['/login']);
  };
}
