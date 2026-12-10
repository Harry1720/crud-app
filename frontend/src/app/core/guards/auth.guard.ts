import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  if (auth.isLoggedIn()) return true;

  auth.login();
  return false;
};

export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isLoggedIn()) {
    auth.login();
    return false;
  }

  const roles = route.data['roles'] as string[] | undefined;
  if (!roles?.length || auth.hasAnyRole(roles)) return true;

  return auth.refreshAccessToken()
    .then(() => auth.hasAnyRole(roles) || router.parseUrl('/forbidden'))
    .catch(() => router.parseUrl('/session-expired'));
};
