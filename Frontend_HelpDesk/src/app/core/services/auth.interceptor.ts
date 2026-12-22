import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/') || (request.url === '/api/session' && request.method === 'POST')) return next(request);
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.session()?.token;
  const requete = token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;
  return next(requete).pipe(catchError((error: HttpErrorResponse) => {
    if (error.status === 401 && token) {
      auth.effacerSession();
      void router.navigateByUrl('/login');
    }
    return throwError(() => error);
  }));
};
