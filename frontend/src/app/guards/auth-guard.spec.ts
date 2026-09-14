import { TestBed } from '@angular/core/testing';
import { Router, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { AuthGuard } from './auth-guard';
import { Auth } from '../services/auth';
import { AuthResponseDTO } from '../models/auth.model';

describe('AuthGuard (5A Route Protection & P5-16 Admin Authorization Enforcement)', () => {
  let guard: AuthGuard;
  let routerSpy: jasmine.SpyObj<Router>;
  let authService: Auth;

  beforeEach(() => {
    routerSpy = jasmine.createSpyObj('Router', ['navigate']);

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        AuthGuard,
        Auth,
        { provide: Router, useValue: routerSpy }
      ]
    });
    guard = TestBed.inject(AuthGuard);
    authService = TestBed.inject(Auth);
  });

  it('should be created', () => {
    expect(guard).toBeTruthy();
  });

  it('should allow activation when authenticated and route has no role restriction', () => {
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    const route = { data: {} } as ActivatedRouteSnapshot;
    const state = { url: '/facilities' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeTrue();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('should allow activation when authenticated user has required ROLE_ADMIN for /admin-dashboard', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin',
      roles: ['ROLE_ADMIN']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeTrue();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  // =========================================================================
  // P5-16: EXPLICIT REJECTION TESTS FOR ALL NON-ADMIN ROLES ON ADMIN ROUTES
  // =========================================================================

  it('should REJECT /admin-dashboard and redirect to / for ROLE_PLAYER', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'p1',
      email: 'player@turf.com',
      name: 'Player',
      roles: ['ROLE_PLAYER']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  it('should REJECT /admin-dashboard and redirect to / for ROLE_OWNER', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'o1',
      email: 'owner@turf.com',
      name: 'Owner',
      roles: ['ROLE_OWNER']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  it('should REJECT /admin-dashboard and redirect to / for ROLE_MANAGER', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'm1',
      email: 'manager@turf.com',
      name: 'Manager',
      roles: ['ROLE_MANAGER']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  it('should REJECT /admin-dashboard and redirect to / for ROLE_COACH', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'c1',
      email: 'coach@turf.com',
      name: 'Coach',
      roles: ['ROLE_COACH']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  it('should REJECT newly added /admin/master-data route for non-admin roles', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'p1',
      email: 'player@turf.com',
      name: 'Player',
      roles: ['ROLE_PLAYER']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin/master-data' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  it('should REJECT newly added /admin/payments route for non-admin roles', () => {
    const user: AuthResponseDTO = {
      token: 'token',
      userId: 'p1',
      email: 'player@turf.com',
      name: 'Player',
      roles: ['ROLE_PLAYER']
    };
    spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
    spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(user);

    const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin/payments' } as RouterStateSnapshot;

    const result = guard.canActivate(route, state);
    expect(result).toBeFalse();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
  });

  // =========================================================================
  // GATE 2: OWNER, MANAGER, PLAYER, COACH ROUTE ACTIVATION & CROSS-ROLE REJECTION
  // =========================================================================

  describe('Gate 2 Role-Based Route Guarding (OWNER, MANAGER, PLAYER, COACH)', () => {
    const ownerUser: AuthResponseDTO = {
      token: 'token',
      userId: 'o1',
      email: 'owner@turf.com',
      name: 'Owner',
      roles: ['ROLE_OWNER']
    };

    const managerUser: AuthResponseDTO = {
      token: 'token',
      userId: 'm1',
      email: 'manager@turf.com',
      name: 'Manager',
      roles: ['ROLE_MANAGER']
    };

    const playerUser: AuthResponseDTO = {
      token: 'token',
      userId: 'p1',
      email: 'player@turf.com',
      name: 'Player',
      roles: ['ROLE_PLAYER']
    };

    const coachUser: AuthResponseDTO = {
      token: 'token',
      userId: 'c1',
      email: 'coach@turf.com',
      name: 'Coach',
      roles: ['ROLE_COACH']
    };

    it('should ALLOW /owner-dashboard and /facilities/create for ROLE_OWNER', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(ownerUser);

      const ownerRoute = { data: { roles: ['ROLE_OWNER'] } } as unknown as ActivatedRouteSnapshot;
      const state1 = { url: '/owner-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(ownerRoute, state1)).toBeTrue();

      const state2 = { url: '/facilities/create' } as RouterStateSnapshot;
      expect(guard.canActivate(ownerRoute, state2)).toBeTrue();
      expect(routerSpy.navigate).not.toHaveBeenCalled();
    });

    it('should REJECT /manager-dashboard and /coach-dashboard for ROLE_OWNER and redirect to /', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(ownerUser);

      const managerRoute = { data: { roles: ['ROLE_MANAGER'] } } as unknown as ActivatedRouteSnapshot;
      const state1 = { url: '/manager-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(managerRoute, state1)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const coachRoute = { data: { roles: ['ROLE_COACH'] } } as unknown as ActivatedRouteSnapshot;
      const state2 = { url: '/coach-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(coachRoute, state2)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
    });

    it('should ALLOW /manager-dashboard for ROLE_MANAGER', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(managerUser);

      const managerRoute = { data: { roles: ['ROLE_MANAGER'] } } as unknown as ActivatedRouteSnapshot;
      const state = { url: '/manager-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(managerRoute, state)).toBeTrue();
      expect(routerSpy.navigate).not.toHaveBeenCalled();
    });

    it('should REJECT /owner-dashboard and /facilities/create for ROLE_MANAGER and redirect to /', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(managerUser);

      const ownerRoute = { data: { roles: ['ROLE_OWNER'] } } as unknown as ActivatedRouteSnapshot;
      const state1 = { url: '/owner-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(ownerRoute, state1)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const state2 = { url: '/facilities/create' } as RouterStateSnapshot;
      expect(guard.canActivate(ownerRoute, state2)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
    });

    it('should ALLOW /player-home and /player/profile for ROLE_PLAYER', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(playerUser);

      const playerRoute = { data: { roles: ['ROLE_PLAYER'] } } as unknown as ActivatedRouteSnapshot;
      const state1 = { url: '/player-home' } as RouterStateSnapshot;
      expect(guard.canActivate(playerRoute, state1)).toBeTrue();

      const state2 = { url: '/player/profile' } as RouterStateSnapshot;
      expect(guard.canActivate(playerRoute, state2)).toBeTrue();
      expect(routerSpy.navigate).not.toHaveBeenCalled();
    });

    it('should REJECT /coach-dashboard, /owner-dashboard, /manager-dashboard for ROLE_PLAYER and redirect to /', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(playerUser);

      const coachRoute = { data: { roles: ['ROLE_COACH'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(coachRoute, { url: '/coach-dashboard' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const ownerRoute = { data: { roles: ['ROLE_OWNER'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(ownerRoute, { url: '/owner-dashboard' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const managerRoute = { data: { roles: ['ROLE_MANAGER'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(managerRoute, { url: '/manager-dashboard' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
    });

    it('should ALLOW /coach-dashboard for ROLE_COACH', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(coachUser);

      const coachRoute = { data: { roles: ['ROLE_COACH'] } } as unknown as ActivatedRouteSnapshot;
      const state = { url: '/coach-dashboard' } as RouterStateSnapshot;
      expect(guard.canActivate(coachRoute, state)).toBeTrue();
      expect(routerSpy.navigate).not.toHaveBeenCalled();
    });

    it('should REJECT /player-home, /player/profile, /owner-dashboard, /manager-dashboard for ROLE_COACH and redirect to /', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(true);
      spyOnProperty(authService, 'currentUserValue', 'get').and.returnValue(coachUser);

      const playerRoute = { data: { roles: ['ROLE_PLAYER'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(playerRoute, { url: '/player-home' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      expect(guard.canActivate(playerRoute, { url: '/player/profile' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const ownerRoute = { data: { roles: ['ROLE_OWNER'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(ownerRoute, { url: '/owner-dashboard' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);

      routerSpy.navigate.calls.reset();
      const managerRoute = { data: { roles: ['ROLE_MANAGER'] } } as unknown as ActivatedRouteSnapshot;
      expect(guard.canActivate(managerRoute, { url: '/manager-dashboard' } as RouterStateSnapshot)).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/']);
    });

    it('should REJECT activation and redirect to /login with returnUrl when not authenticated', () => {
      spyOnProperty(authService, 'isAuthenticated', 'get').and.returnValue(false);

      const route = { data: { roles: ['ROLE_ADMIN'] } } as unknown as ActivatedRouteSnapshot;
      const state = { url: '/admin-dashboard' } as RouterStateSnapshot;

      const result = guard.canActivate(route, state);
      expect(result).toBeFalse();
      expect(routerSpy.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/admin-dashboard' } });
    });
  });
});
