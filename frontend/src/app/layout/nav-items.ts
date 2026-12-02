import { Role } from '../core/auth/session.service';

export interface NavItem {
  label: string;
  path: string;
  /** Shown to anyone when omitted; otherwise only to users with one of these roles. */
  roles?: Role[];
  /** Shown only when signed out. */
  signedOutOnly?: boolean;
  exact?: boolean;
}

/** Main navigation. Add your page here with the roles that may see it. */
export const NAV_ITEMS: NavItem[] = [
  { label: 'Browse hikes', path: '/', exact: true },
  { label: 'My sign-ups', path: '/my-sign-ups', roles: ['HIKER'] },
  { label: 'My organized hikes', path: '/hikes/organized', roles: ['ORGANIZER'] },
  { label: 'Create hike', path: '/hikes/new', roles: ['ORGANIZER'] },
  { label: 'My profile', path: '/profile', roles: ['HIKER'] },
  { label: 'All hikes', path: '/admin/hikes', roles: ['ADMIN'] },
  { label: 'Hikers', path: '/admin/hikers', roles: ['ADMIN'] },
  { label: 'Reports', path: '/admin/reports', roles: ['ADMIN'] },
  { label: 'Triggers', path: '/admin/triggers', roles: ['ADMIN'] },
  { label: 'Register', path: '/register', signedOutOnly: true },
];
