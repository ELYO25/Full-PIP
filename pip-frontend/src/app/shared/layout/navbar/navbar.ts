import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss',
})
export class Navbar {
  constructor(private auth: AuthService, private router: Router) {}

  get username(): string {
    return this.auth.snapshot.username || 'Utilisateur';
  }

  logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/login');
  }
}