import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../services/auth.service';
import type { RoleName } from '../../../constants/roles';

type NavItem = {
  label: string;
  icon: string;
  path: string;
  roles?: RoleName[]; // si absent => visible pour tous les rôles connectés
};

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss',
})
export class Sidebar {
  constructor(private auth: AuthService) {}

  private readonly items: NavItem[] = [
    { label: 'Dashboard', icon: '📊', path: '/dashboard' },

    { label: 'Projets', icon: '📁', path: '/projets' },
    { label: 'Cartographie', icon: '🗺️', path: '/cartographie' }, // VISITEUR autorisé

    { label: 'Suivi budgétaire', icon: '💰', path: '/suivi-budgetaire', roles: ['ADMIN', 'MINISTERE'] },
    { label: 'Suivi trimestriel', icon: '📆', path: '/suivi-trimestriel' },

    { label: 'Référentiels', icon: '🏛️', path: '/referentiels', roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] },

    { label: 'Utilisateurs', icon: '👥', path: '/utilisateurs', roles: ['ADMIN'] },

    { label: 'Logs', icon: '🧾', path: '/logs', roles: ['ADMIN', 'AUDITEUR'] },
    { label: 'Journal', icon: '🗞️', path: '/journal', roles: ['ADMIN', 'AUDITEUR'] },

    { label: 'Exports', icon: '📤', path: '/exports', roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] },
    { label: 'Prédictions', icon: '🤖', path: '/predictions', roles: ['ADMIN', 'MINISTERE'] },
  ];

  get role(): RoleName | null {
    return this.auth.snapshot.role;
  }

  get visibleItems(): NavItem[] {
    const role = this.role;
    if (!role) return [];
    return this.items.filter((it) => !it.roles || it.roles.includes(role));
  }
}