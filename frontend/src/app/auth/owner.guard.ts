import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

export const ownerGuard = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.role() === 'OWNER') return true;
  router.navigate(['/dashboard']);
  return false;
};
