import { Routes } from '@angular/router';


import { Login } from './pages/auth/login/login';
import { Forbidden } from './pages/auth/forbidden/forbidden';

import { Dashboard } from './pages/dashboard/dashboard';


import { Cartographie } from './pages/cartographie/cartographie';

import { SuiviBudgetaire } from './pages/suivi-budgetaire/suivi-budgetaire';
import { SuiviTrimestriel } from './pages/suivi-trimestriel/suivi-trimestriel';

import { Referentiels } from './pages/referentiels/referentiels';
import { Utilisateurs } from './pages/utilisateurs/utilisateurs';
import { Logs } from './pages/logs/logs';
import { Journal } from './pages/journal/journal';
import { Exports } from './pages/exports/exports';
import { Predictions } from './pages/predictions/predictions';


import { AuthGuard } from './security/auth.guard';
import { RoleGuard } from './security/role.guard';
import { NotFoundPage } from './pages/not-found-page/not-found-page';
import { Shell } from './shared/layout/shell/shell';
import { Details } from './pages/projets/details/details';
import { Form } from './pages/projets/form/form';
import { List } from './pages/projets/list/list';
import { Suivi } from './pages/projets/suivi/suivi';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'forbidden', component: Forbidden },

  {
    path: '',
    component: Shell,
    canActivateChild: [AuthGuard],
    children: [
      { path: 'dashboard', component: Dashboard },

      { path: 'projets', component: List },
      { path: 'projets/nouveau', component: Form, data: { roles: ['ADMIN', 'MINISTERE'] }, canActivate: [RoleGuard] },
      { path: 'projets/:id', component: Details },
      { path: 'projets/:id/modifier', component: Form, data: { roles: ['ADMIN', 'MINISTERE'] }, canActivate: [RoleGuard] },
      { path: 'projets/:id/suivi', component: Suivi, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] }, canActivate: [RoleGuard] },
      { path: 'projets/:id/budget', component: SuiviBudgetaire, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] }, canActivate: [RoleGuard] },
      { path: 'projets/:id/trimestres', component: SuiviTrimestriel, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] }, canActivate: [RoleGuard] },

      { path: 'cartographie', component: Cartographie, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR', 'VISITEUR'] }, canActivate: [RoleGuard] },

      { path: 'suivi-budgetaire', component: SuiviBudgetaire, data: { roles: ['ADMIN', 'MINISTERE'] }, canActivate: [RoleGuard] },
      { path: 'suivi-trimestriel', component: SuiviTrimestriel },
      { path: 'projets/:id/budget', component: SuiviBudgetaire },
      { path: 'projets/:id/trimestres', component: SuiviTrimestriel },

      { path: 'referentiels', component: Referentiels, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] }, canActivate: [RoleGuard] },
      { path: 'utilisateurs', component: Utilisateurs, data: { roles: ['ADMIN'] }, canActivate: [RoleGuard] },

      { path: 'logs', component: Logs, data: { roles: ['ADMIN', 'AUDITEUR'] }, canActivate: [RoleGuard] },
      { path: 'journal', component: Journal, data: { roles: ['ADMIN', 'AUDITEUR'] }, canActivate: [RoleGuard] },

      { path: 'exports', component: Exports, data: { roles: ['ADMIN', 'MINISTERE', 'AUDITEUR'] }, canActivate: [RoleGuard] },
      { path: 'predictions', component: Predictions, data: { roles: ['ADMIN', 'MINISTERE'] }, canActivate: [RoleGuard] },

      { path: '**', component: NotFoundPage },
    ],
  },
];