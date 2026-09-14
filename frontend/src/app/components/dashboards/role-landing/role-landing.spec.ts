import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { RoleLanding } from './role-landing';
import { Auth } from '../../../services/auth';
import { AuthResponseDTO } from '../../../models/auth.model';

describe('RoleLanding Component (5A Landing Routing)', () => {
  let component: RoleLanding;
  let fixture: ComponentFixture<RoleLanding>;
  let router: Router;
  let authServiceSpy: jasmine.SpyObj<Auth>;

  beforeEach(async () => {
    authServiceSpy = jasmine.createSpyObj('Auth', [], {
      isAuthenticated: false,
      currentUserValue: null
    });

    await TestBed.configureTestingModule({
      declarations: [RoleLanding],
      imports: [RouterTestingModule, HttpClientTestingModule],
      providers: [
        { provide: Auth, useValue: authServiceSpy }
      ]
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(RoleLanding);
    component = fixture.componentInstance;
  });

  it('should redirect to /login when user is unauthenticated', () => {
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(false);
    fixture.detectChanges();

    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should redirect to /admin-dashboard when user is Admin', () => {
    const adminUser: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin',
      roles: ['ROLE_ADMIN']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(adminUser);

    fixture.detectChanges();
    expect(router.navigate).toHaveBeenCalledWith(['/admin-dashboard']);
  });

  it('should redirect to /owner-dashboard when user is Owner', () => {
    const ownerUser: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u2',
      email: 'owner@turf.com',
      name: 'Owner',
      roles: ['ROLE_OWNER']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(ownerUser);

    fixture.detectChanges();
    expect(router.navigate).toHaveBeenCalledWith(['/owner-dashboard']);
  });

  it('should redirect to /manager-dashboard when user is Manager', () => {
    const managerUser: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u3',
      email: 'manager@turf.com',
      name: 'Manager',
      roles: ['ROLE_MANAGER']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(managerUser);

    fixture.detectChanges();
    expect(router.navigate).toHaveBeenCalledWith(['/manager-dashboard']);
  });

  it('should redirect to /coach-dashboard when user is Coach', () => {
    const coachUser: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u4',
      email: 'coach@turf.com',
      name: 'Coach',
      roles: ['ROLE_COACH']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(coachUser);

    fixture.detectChanges();
    expect(router.navigate).toHaveBeenCalledWith(['/coach-dashboard']);
  });

  it('should redirect to /player-home when user is Player', () => {
    const playerUser: AuthResponseDTO = {
      token: 'jwt',
      userId: 'u5',
      email: 'player@turf.com',
      name: 'Player',
      roles: ['ROLE_PLAYER']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(playerUser);

    fixture.detectChanges();
    expect(router.navigate).toHaveBeenCalledWith(['/player-home']);
  });
});
