import { Injectable } from '@angular/core';
import { HttpRequest, HttpHandler, HttpEvent, HttpInterceptor, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';
import { Auth } from '../services/auth';

@Injectable()
export class JwtInterceptor implements HttpInterceptor {
  constructor(private authService: Auth, private router: Router) {}

  intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    const currentUser = this.authService.currentUserValue;
    const isApiUrl = request.url.startsWith('http://localhost:8080/api') || request.url.startsWith('/api') || request.url.includes('/api/');
    
    if (currentUser && currentUser.token && isApiUrl) {
      request = request.clone({
        setHeaders: {
          Authorization: `Bearer ${currentUser.token}`
        }
      });
    }

    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {
        // P4-32: 401 Unauthorized handling
        if (error.status === 401) {
          // Token is missing, invalid, or expired.
          // Clear credentials and route to login if user had an active session.
          if (this.authService.isAuthenticated) {
            this.authService.logout();
            this.router.navigate(['/login'], { queryParams: { error: 'session_expired' } });
          }
        }
        // P4-33: 403 Forbidden handling
        // Authenticated but forbidden (role/ownership/assignment failure).
        // DO NOT log out, DO NOT clear token, DO NOT redirect to login.
        return throwError(() => error);
      })
    );
  }
}
