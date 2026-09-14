import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { HttpRequest, HttpHandler, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { JwtInterceptor } from './jwt-interceptor';
import { Auth } from '../services/auth';
import { AuthResponseDTO } from '../models/auth.model';

describe('JwtInterceptor (5A Security & JWT Regression)', () => {
  let interceptor: JwtInterceptor;
  let routerSpy: jasmine.SpyObj<Router>;
  let authServiceSpy: jasmine.SpyObj<Auth>;

  beforeEach(() => {
    routerSpy = jasmine.createSpyObj('Router', ['navigate']);
    authServiceSpy = jasmine.createSpyObj('Auth', ['logout'], {
      currentUserValue: null,
      isAuthenticated: false
    });

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        JwtInterceptor,
        { provide: Auth, useValue: authServiceSpy },
        { provide: Router, useValue: routerSpy }
      ]
    });
    interceptor = TestBed.inject(JwtInterceptor);
  });

  it('should be created', () => {
    expect(interceptor).toBeTruthy();
  });

  it('should attach Authorization Bearer header when token is present for API request', (done) => {
    const user: AuthResponseDTO = {
      token: 'jwt-xyz-789',
      userId: 'u1',
      email: 'admin@turf.com',
      name: 'Admin',
      roles: ['ROLE_ADMIN']
    };
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(user);

    const req = new HttpRequest('GET', 'http://localhost:8080/api/admin-dashboard');
    const next: HttpHandler = {
      handle: (clonedReq: HttpRequest<any>) => {
        expect(clonedReq.headers.get('Authorization')).toBe('Bearer jwt-xyz-789');
        return of(new HttpResponse({ status: 200 }));
      }
    };

    interceptor.intercept(req, next).subscribe({
      next: () => done()
    });
  });

  it('should NOT attach Authorization header when user is unauthenticated', (done) => {
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'currentUserValue')?.get as jasmine.Spy).and.returnValue(null);

    const req = new HttpRequest('GET', 'http://localhost:8080/api/auth/login');
    const next: HttpHandler = {
      handle: (clonedReq: HttpRequest<any>) => {
        expect(clonedReq.headers.has('Authorization')).toBeFalse();
        return of(new HttpResponse({ status: 200 }));
      }
    };

    interceptor.intercept(req, next).subscribe({
      next: () => done()
    });
  });

  it('should logout and redirect to /login?error=session_expired upon 401 error', (done) => {
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);

    const req = new HttpRequest('GET', 'http://localhost:8080/api/facilities');
    const next: HttpHandler = {
      handle: () => throwError(() => new HttpErrorResponse({ status: 401 }))
    };

    interceptor.intercept(req, next).subscribe({
      error: (err) => {
        expect(err.status).toBe(401);
        expect(authServiceSpy.logout).toHaveBeenCalled();
        expect(routerSpy.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { error: 'session_expired' } });
        done();
      }
    });
  });

  it('should NOT logout upon 403 Forbidden error', (done) => {
    (Object.getOwnPropertyDescriptor(authServiceSpy, 'isAuthenticated')?.get as jasmine.Spy).and.returnValue(true);

    const req = new HttpRequest('GET', 'http://localhost:8080/api/admin/users');
    const next: HttpHandler = {
      handle: () => throwError(() => new HttpErrorResponse({ status: 403 }))
    };

    interceptor.intercept(req, next).subscribe({
      error: (err) => {
        expect(err.status).toBe(403);
        expect(authServiceSpy.logout).not.toHaveBeenCalled();
        expect(routerSpy.navigate).not.toHaveBeenCalled();
        done();
      }
    });
  });
});
