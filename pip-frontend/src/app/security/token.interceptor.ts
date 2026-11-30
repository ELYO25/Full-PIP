import { Injectable } from '@angular/core';
import {
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from '../services/auth.service';

@Injectable()
export class TokenInterceptor implements HttpInterceptor {
  constructor(private auth: AuthService) {}

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // On NE skip QUE login/refresh (sinon /api/auth/me n'a pas le Bearer)
    const isLogin = req.url.includes('/api/auth/login');
    const isRefresh = req.url.includes('/api/auth/refresh');
    if (isLogin || isRefresh) return next.handle(req);

    const token = this.auth.snapshot.accessToken;
    if (!token) return next.handle(req);

    return next.handle(
      req.clone({
        setHeaders: { Authorization: `Bearer ${token}` },
      })
    );
  }
}