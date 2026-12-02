import { Injectable, computed, signal } from '@angular/core';

export type Role = 'HIKER' | 'ORGANIZER' | 'ADMIN';

export interface SessionUser {
  /** Account email; the backend uses it as the actor subject. */
  subject: string;
  displayName: string;
  roles: Role[];
}

/**
 * Who is signed in. Every page, guard and the nav bar read the user from here.
 *
 * TEMPORARY (Person 3 skeleton): the user is picked from the sample accounts in the header and sent
 * to the backend as the X-Actor-Subject header. Person 1: replace signIn/signOut with the real login,
 * keep the `user`, `isSignedIn` and `hasRole` API so pages and guards keep working.
 */
@Injectable({ providedIn: 'root' })
export class SessionService {
  static readonly SAMPLE_USERS: SessionUser[] = [
    { subject: 'organizer@cairn.example', displayName: 'Bea (organizer)', roles: ['HIKER', 'ORGANIZER'] },
    { subject: 'organizer2@cairn.example', displayName: 'Cal (organizer)', roles: ['HIKER', 'ORGANIZER'] },
    { subject: 'hiker@cairn.example', displayName: 'Alex (hiker)', roles: ['HIKER'] },
    { subject: 'admin@cairn.example', displayName: 'Morgan (admin)', roles: ['ADMIN'] },
  ];
  private static readonly STORAGE_KEY = 'carhms.devSubject';

  private readonly current = signal<SessionUser | null>(this.restore());

  readonly user = this.current.asReadonly();
  readonly isSignedIn = computed(() => this.current() !== null);

  hasRole(...roles: Role[]): boolean {
    const user = this.current();
    return !!user && roles.some((role) => user.roles.includes(role));
  }

  signInAs(subject: string | null): void {
    const user = SessionService.SAMPLE_USERS.find((u) => u.subject === subject) ?? null;
    this.current.set(user);
    try {
      if (user) localStorage.setItem(SessionService.STORAGE_KEY, user.subject);
      else localStorage.removeItem(SessionService.STORAGE_KEY);
    } catch {
      /* storage unavailable: the choice lasts until reload */
    }
  }

  signOut(): void {
    this.signInAs(null);
  }

  private restore(): SessionUser | null {
    try {
      const subject = localStorage.getItem(SessionService.STORAGE_KEY);
      return SessionService.SAMPLE_USERS.find((u) => u.subject === subject) ?? null;
    } catch {
      return null;
    }
  }
}
