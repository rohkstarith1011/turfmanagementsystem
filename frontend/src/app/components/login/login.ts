import { Component, OnInit } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { Auth } from '../../services/auth';
import { AuthRequestDTO } from '../../models/auth.model';
import { extractErrorMessage } from '../../models/error.model';

@Component({
  selector: 'app-login',
  templateUrl: './login.html',
  styleUrls: ['./login.css'],
  standalone: false
})
export class Login implements OnInit {
  model: AuthRequestDTO = { email: '', password: '' };
  loading = false;
  error = '';
  infoMessage = '';
  returnUrl = '/';

  constructor(
    private authService: Auth,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    if (this.authService.isAuthenticated) {
      const roles = this.authService.currentUserValue?.roles || [];
      this.navigateToRoleDashboard(roles);
      return;
    }
    this.returnUrl = this.route.snapshot.queryParams['returnUrl'] || '/';
    if (this.route.snapshot.queryParams['error'] === 'session_expired') {
      this.infoMessage = 'Your session has expired. Please log in again.';
    }
  }

  onSubmit(): void {
    this.loading = true;
    this.error = '';
    this.infoMessage = '';
    
    this.authService.login(this.model).subscribe({
      next: (response) => {
        if (this.returnUrl && this.returnUrl !== '/') {
          this.router.navigate([this.returnUrl]);
        } else {
          this.navigateToRoleDashboard(response.roles || []);
        }
      },
      error: (error) => {
        this.error = extractErrorMessage(error);
        this.loading = false;
      }
    });
  }

  private navigateToRoleDashboard(roles: string[]): void {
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
