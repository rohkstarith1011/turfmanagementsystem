import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { AuthResponseDTO } from '../../models/auth.model';

@Component({
  selector: 'app-header',
  templateUrl: './header.html',
  styleUrls: ['./header.css'],
  standalone: false
})
export class Header implements OnInit {
  currentUser: AuthResponseDTO | null = null;
  isMenuCollapsed = true;

  constructor(
    private authService: Auth,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(user => {
      this.currentUser = user;
    });
  }

  toggleMenu(): void {
    this.isMenuCollapsed = !this.isMenuCollapsed;
  }

  closeMenu(): void {
    this.isMenuCollapsed = true;
  }

  hasRole(role: string): boolean {
    return this.authService.hasRole(role);
  }

  getPrimaryRoleLabel(): string {
    if (!this.currentUser || !this.currentUser.roles || this.currentUser.roles.length === 0) {
      return '';
    }
    const roles = this.currentUser.roles;
    if (roles.includes('ROLE_ADMIN') || roles.includes('ADMIN')) return 'Admin';
    if (roles.includes('ROLE_OWNER') || roles.includes('OWNER')) return 'Turf Owner';
    if (roles.includes('ROLE_MANAGER') || roles.includes('MANAGER')) return 'Turf Manager';
    if (roles.includes('ROLE_COACH') || roles.includes('COACH')) return 'Coach';
    return 'Player';
  }

  logout(): void {
    this.closeMenu();
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
