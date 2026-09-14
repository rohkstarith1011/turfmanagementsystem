import { Injectable } from '@angular/core';
import { CanActivate, Router, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { Auth } from '../services/auth';

@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {
  
  constructor(private router: Router, private authService: Auth) {}

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean {
    if (this.authService.isAuthenticated) {
      if (route.data['roles']) {
        const userRoles = this.authService.currentUserValue?.roles || [];
        const requiredRoles: string[] = route.data['roles'];
        const normalizedUserRoles = userRoles.map(r => r.startsWith('ROLE_') ? r : `ROLE_${r}`);
        const normalizedRequiredRoles = requiredRoles.map(r => r.startsWith('ROLE_') ? r : `ROLE_${r}`);
        const hasRole = normalizedRequiredRoles.some(role => normalizedUserRoles.includes(role));
        
        if (!hasRole) {
          this.router.navigate(['/']);
          return false;
        }
      }
      return true;
    }

    this.router.navigate(['/login'], { queryParams: { returnUrl: state.url } });
    return false;
  }
}
