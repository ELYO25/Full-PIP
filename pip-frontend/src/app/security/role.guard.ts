import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import type { RoleName } from '../constants/roles';

@Injectable({ providedIn: 'root' })
export class RoleGuard implements CanActivate {
  constructor(private auth: AuthService, private router: Router) {}

  canActivate(route: ActivatedRouteSnapshot): boolean {
    const allowed = (route.data?.['roles'] as RoleName[] | undefined) ?? [];
    if (allowed.length === 0) return true;

    const role = this.auth.snapshot.role;
    if (role && allowed.includes(role)) return true;

    this.router.navigateByUrl('/forbidden');
    return false;
  }
}