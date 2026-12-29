import { HttpInterceptorFn, HttpContextToken } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificationService } from '../services/notification.service';
import { AuthService } from '../../shared/services/auth.service';

export const SUPPRESS_ERROR_NOTIFICATION = new HttpContextToken<boolean>(() => false);

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notification = inject(NotificationService);
  const authService = inject(AuthService);

  const isAuthRequest = req.url.includes('/api/auth/');
  const suppressNotification = req.context.get(SUPPRESS_ERROR_NOTIFICATION);

  return next(req).pipe(
    catchError((error) => {
      let message = 'An unexpected error occurred. Please try again.';

      if (error.status === 0) {
        message = 'Connection error. Please check your network and try again.';
      } else if (error.status === 400) {
        message = error.error?.message || 'Invalid data. Please check your input.';
      } else if (error.status === 401) {
        if (!isAuthRequest) {
          authService.logout();
          message = 'Your session has expired. Please sign in again.';
        } else {
          message = error.error?.message || 'Invalid credentials.';
        }
      } else if (error.status === 403) {
        message = 'You do not have permission to perform this action.';
      } else if (error.status === 404) {
        message = error.error?.message || 'Resource not found.';
      } else if (error.status >= 500) {
        message = error.error?.message || 'Server error. Please try again later.';
      }

      if (!isAuthRequest && !suppressNotification) {
        notification.error(message);
      }

      const err = error.error?.message || error.message || message;
      return throwError(() => new Error(err));
    }),
  );
};
