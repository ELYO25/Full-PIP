import { Injectable } from '@angular/core';
import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import {
  Observable,
  Subject,
  catchError,
  filter,
  finalize,
  switchMap,
  take,
  throwError,
} from 'rxjs';
import { AuthService } from '../services/auth.service';

@Injectable()
export class RefreshInterceptor implements HttpInterceptor {
  private refreshing = false;
  private refreshDone$ = new Subject<string | null>();

  constructor(private auth: AuthService) {}

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    return next.handle(req).pipe(
      catchError((err: unknown) => {
        if (!(err instanceof HttpErrorResponse)) return throwError(() => err);

        const isLogin = req.url.includes('/api/auth/login');
        const isRefresh = req.url.includes('/api/auth/refresh');
        // éviter boucle refresh sur login/refresh uniquement
        if (isLogin || isRefresh) return throwError(() => err);

        if (err.status !== 401) return throwError(() => err);

        const refreshToken = this.auth.snapshot.refreshToken;
        if (!refreshToken) {
          this.auth.clearAll();
          return throwError(() => err);
        }

        if (this.refreshing) {
          return this.refreshDone$.pipe(
            filter(() => true),
            take(1),
            switchMap((newAccess) => {
              if (!newAccess) return throwError(() => err);
              return next.handle(this.withBearer(req, newAccess));
            })
          );
        }

        this.refreshing = true;

        return this.auth.refresh(refreshToken).pipe(
          switchMap((state) => {
            const newAccess = state.accessToken;
            this.refreshDone$.next(newAccess);
            if (!newAccess) return throwError(() => err);
            return next.handle(this.withBearer(req, newAccess));
          }),
          catchError((e) => {
            this.refreshDone$.next(null);
            this.auth.clearAll();
            return throwError(() => e);
          }),
          finalize(() => {
            this.refreshing = false;
          })
        );
      })
    );
  }

  private withBearer(req: HttpRequest<any>, token: string) {
    return req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }
}