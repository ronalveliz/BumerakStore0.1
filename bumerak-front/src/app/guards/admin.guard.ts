import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Auth } from '../services/auth';

export const adminGuard: CanActivateFn = (route, state) => {
  const authService = inject(Auth);
  const router = inject(Router);

  if (route.data['ownerOnly'] && !(authService.isLoggedIn() && authService.isSuperAdmin())) {
    return router.parseUrl('/login');
  }

  // Verificamos que esté logueado Y que su rol sea Admin
  if (authService.isLoggedIn() && authService.isAdmin()) {
    return true;
  } else {
    alert('Acceso denegado. Solo los administradores pueden entrar aquí.');
    router.navigate(['/catalog']);
    return false;
  }
};