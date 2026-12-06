import { Routes } from '@angular/router';
import { roleGuard } from './core/auth/role.guard';

const placeholder = () => import('./features/placeholder/placeholder.component').then((m) => m.PlaceholderComponent);

/**
 * All routes. Pages are lazy-loaded. Routes still using `placeholder` are waiting for their owner:
 * swap `loadComponent` for the real page and keep the guard.
 */
export const routes: Routes = [
  // Person 4
  { path: '', pathMatch: 'full', title: 'Browse hikes',
    loadComponent: () => import('./features/hikes/browse-hikes/browse-hikes.component').then((m) => m.BrowseHikesComponent) },
  { path: 'my-sign-ups', title: 'My sign-ups', canActivate: [roleGuard('HIKER')],
    loadComponent: () => import('./features/hikes/my-sign-ups/my-sign-ups.component').then((m) => m.MySignUpsComponent) },

  // Person 3
  { path: 'hikes/new', title: 'Create a hike', canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./features/hikes/create-hike/create-hike.component').then((m) => m.CreateHikeComponent) },
  { path: 'hikes/organized', title: 'My organized hikes', canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./features/hikes/organized-hikes/organized-hikes.component').then((m) => m.OrganizedHikesComponent) },
  { path: 'admin/hikes', title: 'All hikes', canActivate: [roleGuard('ADMIN')],
    loadComponent: () => import('./features/admin/admin-hikes/admin-hikes.component').then((m) => m.AdminHikesComponent) },

  // Person 1
  {
    path: 'login',
    title: 'Sign in',
    loadComponent: () =>
      import('./features/auth/login.component').then((m) => m.LoginComponent)
  },
  {path: 'register', title: 'Register', loadComponent: () =>
      import('./features/auth/register.component').then((m) => m.RegisterComponent),},
  { path: 'profile', title: 'My profile', canActivate: [roleGuard('HIKER')],
    loadComponent: () =>
      import('./features/profile/profile.component').then((m) => m.ProfileComponent) },
  {
    path: 'admin/hikers',
    title: 'Hiker Management',
    canActivate: [roleGuard('ADMIN')],
    loadComponent: () =>
      import('./features/admin/admin-hikers/admin-hikers.component')
        .then((m) => m.AdminHikersComponent)
  },

  // Person 2
  { path: 'admin/reports', title: 'Trail usage report', canActivate: [roleGuard('ADMIN')], loadComponent: () => import('./features/trail-usage-report/trail-usage-report.component').then(m => m.TrailUsageReportComponent) },

  // Person 5
  { path: 'admin/triggers', title: 'Scheduled jobs', canActivate: [roleGuard('ADMIN')],
    loadComponent: () => import('./features/admin/scheduled-jobs/scheduled-jobs.component').then((m) => m.ScheduledJobsComponent) },

  // Public hike details (keep after the specific /hikes/new and /hikes/organized routes).
  { path: 'hikes/:hikeId', title: 'Hike details',
    loadComponent: () => import('./features/hikes/hike-detail/hike-detail.component').then((m) => m.HikeDetailComponent) },

  // Shared
  { path: 'sign-in-required', title: 'Sign in required', loadComponent: placeholder,
    data: { title: 'Sign in required', message: 'Sign in to open this page.' } },
  { path: 'forbidden', title: 'No access', loadComponent: placeholder,
    data: { title: 'No access', message: 'Your account does not have access to this page.' } },
  { path: '**', title: 'Page not found', loadComponent: placeholder,
    data: { title: 'Page not found', message: 'That page does not exist.' } },
];
