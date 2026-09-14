import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { Login } from './login';
import { Auth } from '../../services/auth';
import { AuthResponseDTO } from '../../models/auth.model';

describe('Login Component (5A Role Landing Routing)', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;
  let router: Router;
  let mockAuthService: jasmine.SpyObj<Auth>;

  beforeEach(async () => {
    mockAuthService = jasmine.createSpyObj('Auth', ['login'], {
      isAuthenticated: false,
      currentUserValue: null
    });

    await TestBed.configureTestingModule({
      declarations: [Login],
      imports: [FormsModule, RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: Auth, useValue: mockAuthService },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParams: {}
            }
          }
        }
      ]
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create Login component', () => {
    expect(component).toBeTruthy();
  });

  it('should redirect to role landing on init if already authenticated as Admin', () => {
    const adminUser: AuthResponseDTO = {
      token: 'token',
      userId: 'admin-1',
      email: 'admin@turf.com',
      name: 'Admin',
      roles: ['ROLE_ADMIN']
    };
    (Object.getOwnPropertyDescriptor(mockAuthService, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(mockAuthService, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(adminUser);

    component.ngOnInit();
    expect(router.navigate).toHaveBeenCalledWith(['/admin-dashboard']);
  });

  it('should navigate to /admin-dashboard on successful Admin login', () => {
    const adminResponse: AuthResponseDTO = {
      token: 'jwt-123',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin User',
      roles: ['ROLE_ADMIN']
    };
    mockAuthService.login.and.returnValue(of(adminResponse));

    component.model = { email: 'admin@turf.com', password: 'password123' };
    component.onSubmit();

    expect(mockAuthService.login).toHaveBeenCalledWith(component.model);
    expect(router.navigate).toHaveBeenCalledWith(['/admin-dashboard']);
  });

  it('should navigate to /owner-dashboard on successful Owner login', () => {
    const ownerResponse: AuthResponseDTO = {
      token: 'jwt-123',
      userId: 'u2',
      email: 'owner@turf.com',
      name: 'Owner User',
      roles: ['ROLE_OWNER']
    };
    mockAuthService.login.and.returnValue(of(ownerResponse));

    component.model = { email: 'owner@turf.com', password: 'password123' };
    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/owner-dashboard']);
  });

  it('should navigate to /manager-dashboard on successful Manager login', () => {
    const managerResponse: AuthResponseDTO = {
      token: 'jwt-123',
      userId: 'u3',
      email: 'manager@turf.com',
      name: 'Manager User',
      roles: ['ROLE_MANAGER']
    };
    mockAuthService.login.and.returnValue(of(managerResponse));

    component.model = { email: 'manager@turf.com', password: 'password123' };
    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/manager-dashboard']);
  });

  it('should navigate to /coach-dashboard on successful Coach login', () => {
    const coachResponse: AuthResponseDTO = {
      token: 'jwt-123',
      userId: 'u4',
      email: 'coach@turf.com',
      name: 'Coach User',
      roles: ['ROLE_COACH']
    };
    mockAuthService.login.and.returnValue(of(coachResponse));

    component.model = { email: 'coach@turf.com', password: 'password123' };
    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/coach-dashboard']);
  });

  it('should navigate to /player-home on successful Player login', () => {
    const playerResponse: AuthResponseDTO = {
      token: 'jwt-123',
      userId: 'u5',
      email: 'player@turf.com',
      name: 'Player User',
      roles: ['ROLE_PLAYER']
    };
    mockAuthService.login.and.returnValue(of(playerResponse));

    component.model = { email: 'player@turf.com', password: 'password123' };
    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/player-home']);
  });

  it('should navigate to returnUrl if custom returnUrl is present', () => {
    component.returnUrl = '/admin/facilities';
    const adminResponse: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin',
      roles: ['ROLE_ADMIN']
    };
    mockAuthService.login.and.returnValue(of(adminResponse));

    component.onSubmit();
    expect(router.navigate).toHaveBeenCalledWith(['/admin/facilities']);
  });

  it('should handle login error properly', () => {
    mockAuthService.login.and.returnValue(throwError(() => ({
      status: 401,
      error: { message: 'Invalid email or password' }
    })));

    component.onSubmit();
    expect(component.loading).toBeFalse();
    expect(component.error).toBeTruthy();
  });
});
