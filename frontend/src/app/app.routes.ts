import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Connexion — Gestion des stages',
    loadComponent: () => import('./pages/login/login').then((m) => m.LoginPage),
  },
  {
    path: 'mes-stages',
    title: 'Mes stages — Gestion des stages',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/mes-stages/mes-stages').then((m) => m.MesStagesPage),
  },
  {
    path: 'stages/:id',
    title: 'Détail du stage — Gestion des stages',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/mon-stage/mon-stage').then((m) => m.MonStagePage),
  },
  {
    path: 'stages/:id/etapes',
    title: 'Mes étapes — Gestion des stages',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/mes-etapes/mes-etapes').then((m) => m.MesEtapesPage),
  },
  {
    path: 'stages/:id/livrables',
    title: 'Mes livrables — Gestion des stages',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/mes-livrables/mes-livrables').then((m) => m.MesLivrablesPage),
  },
  {
    path: 'stages/:id/observations',
    title: 'Observations — Gestion des stages',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/observations/observations').then((m) => m.ObservationsPage),
  },
  { path: '', pathMatch: 'full', redirectTo: 'mes-stages' },
  { path: '**', redirectTo: 'mes-stages' },
];
