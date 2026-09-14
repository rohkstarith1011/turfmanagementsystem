import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { BehaviorSubject } from 'rxjs';
import { Header } from './header';
import { Auth } from '../../services/auth';
import { AuthResponseDTO } from '../../models/auth.model';

describe('Header Component (5A Shell, Responsive P5-08 & Negative Auth P5-16)', () => {
  let component: Header;
  let fixture: ComponentFixture<Header>;
  let router: Router;
  let mockCurrentUser$: BehaviorSubject<AuthResponseDTO | null>;
  let mockAuthService: jasmine.SpyObj<Auth>;

  beforeEach(async () => {
    mockCurrentUser$ = new BehaviorSubject<AuthResponseDTO | null>(null);
    mockAuthService = jasmine.createSpyObj('Auth', ['logout', 'hasRole'], {
      currentUser$: mockCurrentUser$.asObservable(),
      currentUserValue: null,
      isAuthenticated: false
    });

    await TestBed.configureTestingModule({
      declarations: [Header],
      imports: [RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: Auth, useValue: mockAuthService }
      ]
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(Header);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create Header component with menu collapsed', () => {
    expect(component).toBeTruthy();
    expect(component.isMenuCollapsed).toBeTrue();
  });

  it('should toggle mobile menu collapse state and close on command', () => {
    component.toggleMenu();
    expect(component.isMenuCollapsed).toBeFalse();
    component.closeMenu();
    expect(component.isMenuCollapsed).toBeTrue();
  });

  it('should derive correct role labels for all 5 roles', () => {
    component.currentUser = null;
    expect(component.getPrimaryRoleLabel()).toBe('');

    component.currentUser = { token: 't', userId: '1', email: 'a@test.com', name: 'Alice', roles: ['ROLE_ADMIN'] };
    expect(component.getPrimaryRoleLabel()).toBe('Admin');

    component.currentUser = { token: 't', userId: '2', email: 'o@test.com', name: 'Bob', roles: ['ROLE_OWNER'] };
    expect(component.getPrimaryRoleLabel()).toBe('Turf Owner');

    component.currentUser = { token: 't', userId: '3', email: 'm@test.com', name: 'Charlie', roles: ['ROLE_MANAGER'] };
    expect(component.getPrimaryRoleLabel()).toBe('Turf Manager');

    component.currentUser = { token: 't', userId: '4', email: 'c@test.com', name: 'Dave', roles: ['ROLE_COACH'] };
    expect(component.getPrimaryRoleLabel()).toBe('Coach');

    component.currentUser = { token: 't', userId: '5', email: 'p@test.com', name: 'Eve', roles: ['ROLE_PLAYER'] };
    expect(component.getPrimaryRoleLabel()).toBe('Player');
  });

  it('should call authService.logout and navigate to /login upon logout', () => {
    component.isMenuCollapsed = false;
    component.logout();

    expect(mockAuthService.logout).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
    expect(component.isMenuCollapsed).toBeTrue();
  });

  it('should render Login and Register buttons when unauthenticated', () => {
    mockCurrentUser$.next(null);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Login');
    expect(compiled.textContent).toContain('Register');
    expect(compiled.textContent).not.toContain('Logout');
  });

  it('should render user greeting, role badge and logout button when authenticated', () => {
    const testUser: AuthResponseDTO = {
      token: 'jwt-token',
      userId: 'user-admin-1',
      email: 'admin@turf.com',
      name: 'Super Admin',
      roles: ['ROLE_ADMIN']
    };
    mockCurrentUser$.next(testUser);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Super Admin');
    expect(compiled.textContent).toContain('Admin');
    expect(compiled.textContent).toContain('Logout');
    expect(compiled.textContent).not.toContain('Register');
  });

  it('should show all 5 ADMIN navigation links when user has ROLE_ADMIN', () => {
    mockAuthService.hasRole.and.callFake((role: string) => role === 'ADMIN' || role === 'ROLE_ADMIN');
    mockCurrentUser$.next({
      token: 'jwt',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin User',
      roles: ['ROLE_ADMIN']
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).not.toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).not.toBeNull();
  });

  // =========================================================================
  // P5-16: NEGATIVE DOM TESTS FOR ALL NON-ADMIN ROLES & UNAUTHENTICATED
  // =========================================================================

  it('should NOT render any admin navigation links when user has ROLE_PLAYER', () => {
    mockAuthService.hasRole.and.callFake((role: string) => role === 'PLAYER' || role === 'ROLE_PLAYER');
    mockCurrentUser$.next({
      token: 'jwt',
      userId: 'p1',
      email: 'player@turf.com',
      name: 'Player One',
      roles: ['ROLE_PLAYER']
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).toBeNull();
  });

  it('should NOT render any admin navigation links when user has ROLE_OWNER', () => {
    mockAuthService.hasRole.and.callFake((role: string) => role === 'OWNER' || role === 'ROLE_OWNER');
    mockCurrentUser$.next({
      token: 'jwt',
      userId: 'o1',
      email: 'owner@turf.com',
      name: 'Turf Owner',
      roles: ['ROLE_OWNER']
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).toBeNull();
  });

  it('should NOT render any admin navigation links when user has ROLE_MANAGER', () => {
    mockAuthService.hasRole.and.callFake((role: string) => role === 'MANAGER' || role === 'ROLE_MANAGER');
    mockCurrentUser$.next({
      token: 'jwt',
      userId: 'm1',
      email: 'manager@turf.com',
      name: 'Turf Manager',
      roles: ['ROLE_MANAGER']
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).toBeNull();
  });

  it('should NOT render any admin navigation links when user has ROLE_COACH', () => {
    mockAuthService.hasRole.and.callFake((role: string) => role === 'COACH' || role === 'ROLE_COACH');
    mockCurrentUser$.next({
      token: 'jwt',
      userId: 'c1',
      email: 'coach@turf.com',
      name: 'Head Coach',
      roles: ['ROLE_COACH']
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).toBeNull();
  });

  it('should NOT render any admin navigation links when user is unauthenticated', () => {
    mockAuthService.hasRole.and.returnValue(false);
    mockCurrentUser$.next(null);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/users"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/facilities"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/master-data"]')).toBeNull();
    expect(compiled.querySelector('a[routerLink="/admin/payments"]')).toBeNull();
  });

  // =========================================================================
  // RESPONSIVE NAVIGATION MECHANICS (Component Level)
  // (Actual Browser Viewport Dimensions 1280px, 768px, 375px verified via Chrome CDP)
  // =========================================================================

  describe('Responsive Navigation Mechanics (Component Level)', () => {
    beforeEach(() => {
      mockAuthService.hasRole.and.callFake((role: string) => role === 'ADMIN' || role === 'ROLE_ADMIN');
      mockCurrentUser$.next({
        token: 'jwt',
        userId: 'admin1',
        email: 'admin@turf.com',
        name: 'Admin User',
        roles: ['ROLE_ADMIN']
      });
      fixture.detectChanges();
    });

    it('should bind aria-expanded and class.show on toggler and collapse container', () => {
      const toggler = fixture.nativeElement.querySelector('.navbar-toggler') as HTMLButtonElement;
      const collapseEl = fixture.nativeElement.querySelector('.navbar-collapse') as HTMLElement;

      expect(toggler).toBeTruthy();
      expect(toggler.getAttribute('aria-expanded')).toBe('false');
      expect(collapseEl.classList.contains('show')).toBeFalse();

      toggler.click();
      fixture.detectChanges();
      expect(toggler.getAttribute('aria-expanded')).toBe('true');
      expect(collapseEl.classList.contains('show')).toBeTrue();

      toggler.click();
      fixture.detectChanges();
      expect(toggler.getAttribute('aria-expanded')).toBe('false');
      expect(collapseEl.classList.contains('show')).toBeFalse();
    });

    it('should close expanded menu when brand link is clicked', () => {
      component.isMenuCollapsed = false;
      fixture.detectChanges();

      const brand = fixture.nativeElement.querySelector('.navbar-brand') as HTMLElement;
      brand.click();
      fixture.detectChanges();

      expect(component.isMenuCollapsed).toBeTrue();
    });

    it('should close expanded menu when any navigation link is clicked', () => {
      component.isMenuCollapsed = false;
      fixture.detectChanges();

      const adminLink = fixture.nativeElement.querySelector('a[routerLink="/admin-dashboard"]') as HTMLElement;
      adminLink.click();
      fixture.detectChanges();

      expect(component.isMenuCollapsed).toBeTrue();
    });
  });

  // =========================================================================
  // 5C: OWNER & MANAGER NAVIGATION POSITIVE AND NEGATIVE ISOLATION (P5-21, P5-26, P5-29)
  // =========================================================================

  describe('5C Owner and Manager Navigation Isolation', () => {
    it('should show all 3 OWNER navigation links and HIDE manager/player/coach/admin links for ROLE_OWNER (P5-21, P5-29)', () => {
      mockAuthService.hasRole.and.callFake((role: string) => role === 'OWNER' || role === 'ROLE_OWNER');
      mockCurrentUser$.next({
        token: 'jwt',
        userId: 'o1',
        email: 'owner@turf.com',
        name: 'Turf Owner',
        roles: ['ROLE_OWNER']
      });
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      // Positive checks
      expect(compiled.querySelector('a[routerLink="/owner-dashboard"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/facilities"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/facilities/create"]')).not.toBeNull();

      // Negative checks
      expect(compiled.querySelector('a[routerLink="/manager-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player-home"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/search"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/bookings"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/profile"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/coach-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    });

    it('should show all 2 MANAGER navigation links and HIDE owner/player/coach/admin links for ROLE_MANAGER (P5-26, P5-29)', () => {
      mockAuthService.hasRole.and.callFake((role: string) => role === 'MANAGER' || role === 'ROLE_MANAGER');
      mockCurrentUser$.next({
        token: 'jwt',
        userId: 'm1',
        email: 'manager@turf.com',
        name: 'Turf Manager',
        roles: ['ROLE_MANAGER']
      });
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      // Positive checks
      expect(compiled.querySelector('a[routerLink="/manager-dashboard"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/facilities"]')).not.toBeNull();

      // Negative checks
      expect(compiled.querySelector('a[routerLink="/owner-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/facilities/create"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player-home"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/profile"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/coach-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    });
  });

  // =========================================================================
  // 5D: PLAYER & COACH NAVIGATION POSITIVE AND NEGATIVE ISOLATION (P5-31, P5-36, P5-38)
  // =========================================================================

  describe('5D Player and Coach Navigation Isolation', () => {
    it('should show all 6 PLAYER navigation links and HIDE coach/owner/manager/admin links for ROLE_PLAYER (P5-31, P5-38)', () => {
      mockAuthService.hasRole.and.callFake((role: string) => role === 'PLAYER' || role === 'ROLE_PLAYER');
      mockCurrentUser$.next({
        token: 'jwt',
        userId: 'p1',
        email: 'player@turf.com',
        name: 'Player One',
        roles: ['ROLE_PLAYER']
      });
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      // Positive checks
      expect(compiled.querySelector('a[routerLink="/player-home"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/search"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/bookings"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/teams"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/coaches"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/profile"]')).not.toBeNull();

      // Negative checks
      expect(compiled.querySelector('a[routerLink="/coach-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/owner-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/manager-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    });

    it('should show all 2 COACH navigation links and HIDE player/owner/manager/admin links for ROLE_COACH (P5-36, P5-38)', () => {
      mockAuthService.hasRole.and.callFake((role: string) => role === 'COACH' || role === 'ROLE_COACH');
      mockCurrentUser$.next({
        token: 'jwt',
        userId: 'c1',
        email: 'coach@turf.com',
        name: 'Coach One',
        roles: ['ROLE_COACH']
      });
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      // Positive checks
      expect(compiled.querySelector('a[routerLink="/coach-dashboard"]')).not.toBeNull();
      expect(compiled.querySelector('a[routerLink="/coaches"]')).not.toBeNull();

      // Negative checks
      expect(compiled.querySelector('a[routerLink="/player-home"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/search"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/bookings"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/player/profile"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/teams"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/owner-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/manager-dashboard"]')).toBeNull();
      expect(compiled.querySelector('a[routerLink="/admin-dashboard"]')).toBeNull();
    });
  });
});

