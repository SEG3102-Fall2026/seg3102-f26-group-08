import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role, SessionService } from './session.service';

/**
 * Lets the route open only for a signed-in user with one of the roles. Others go to /forbidden.
 * Person 1 owns the final version (redirect to the login page when signed out, return URL, etc.).
 */
export function roleGuard(...roles: Role[]): CanActivateFn {
  return () => {
    const session = inject(SessionService);
    const router = inject(Router);
    if (!session.isSignedIn()) return router.createUrlTree(['/sign-in-required']);
    return session.hasRole(...roles) ? true : router.createUrlTree(['/forbidden']);
  };
}
