import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../../../services/auth';

@Component({
  selector: 'app-role-landing',
  standalone: false,
  template: `
    <div class="d-flex justify-content-center align-items-center py-5">
      <div class="spinner-border text-primary" role="status">
        <span class="visually-hidden">Redirecting...</span>
      </div>
    </div>
  `
})
export class RoleLanding implements OnInit {
  constructor(
    private authService: Auth,
    private router: Router
  ) {}

  ngOnInit(): void {
    if (!this.authService.isAuthenticated) {
      this.router.navigate(['/login']);
      return;
    }

    const user = this.authService.currentUserValue;
    const roles = user?.roles || [];

    if (roles.includes('ROLE_ADMIN') || roles.includes('ADMIN')) {
      this.router.navigate(['/admin-dashboard']);
    } else if (roles.includes('ROLE_OWNER') || roles.includes('OWNER')) {
      this.router.navigate(['/owner-dashboard']);
    } else if (roles.includes('ROLE_MANAGER') || roles.includes('MANAGER')) {
      this.router.navigate(['/manager-dashboard']);
    } else if (roles.includes('ROLE_COACH') || roles.includes('COACH')) {
      this.router.navigate(['/coach-dashboard']);
    } else {
      this.router.navigate(['/player-home']);
    }
  }
}
