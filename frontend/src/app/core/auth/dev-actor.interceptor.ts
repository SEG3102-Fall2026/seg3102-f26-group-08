import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { SessionService } from './session.service';

/**
 * TEMPORARY (Person 3 skeleton): sends the picked sample user as X-Actor-Subject until Spring Security exists.
 * Person 1: replace with the real auth interceptor (session cookie or JWT) and delete this file.
 */
export const devActorInterceptor: HttpInterceptorFn = (req, next) => {
  const user = inject(SessionService).user();
  if (!user || !req.url.startsWith('/api/')) return next(req);
  return next(req.clone({ setHeaders: { 'X-Actor-Subject': user.subject } }));
};
