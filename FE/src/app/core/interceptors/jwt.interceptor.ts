import { HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { StorageService } from '../../shared/services/storage.service';

const excludedPaths = ['/api/auth/login', '/api/auth/register'];

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const storage = inject(StorageService);

  const isExcluded = excludedPaths.some(path => req.url.includes(path));
  if (isExcluded) {
    return next(req);
  }

  const token = storage.getAccessToken();
  if (token) {
    const cloned: HttpRequest<unknown> = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` },
    });
    return next(cloned);
  }

  return next(req);
};
