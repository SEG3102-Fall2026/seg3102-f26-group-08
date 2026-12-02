
import { Injectable, computed, signal, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

export type Role = 'HIKER' | 'ORGANIZER' | 'ADMIN';

export interface SessionUser {
  subject: string;
  displayName: string;
  roles: Role[];
}

interface LoginResponse {
  subject: string;
  displayName: string;
  roles: string[];
}

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);

  private readonly current = signal<SessionUser | null>(null);

  readonly user = this.current.asReadonly();
  readonly isSignedIn = computed(() => this.current() !== null);

  hasRole(...roles: Role[]): boolean {
    const user = this.current();
    return !!user && roles.some((role) => user.roles.includes(role));
  }

  async signIn(email: string, password: string): Promise<void> {
    const response = await firstValueFrom(
      this.http.post<LoginResponse>(
        '/api/auth/login',
        { email, password },
        { withCredentials: true }
      )
    );

    this.current.set(this.toSessionUser(response));
  }

  async restoreSession(): Promise<void> {
    try {
      const response = await firstValueFrom(
        this.http.get<LoginResponse>('/api/auth/me', {
          withCredentials: true
        })
      );

      this.current.set(this.toSessionUser(response));
    } catch {
      this.current.set(null);
    }
  }

  async signOut(): Promise<void> {
    try {
      await firstValueFrom(
        this.http.post('/api/auth/logout', {}, {
          withCredentials: true
        })
      );
    } finally {
      this.current.set(null);
    }
  }

  private toSessionUser(response: LoginResponse): SessionUser {
    return {
      subject: response.subject,
      displayName: response.displayName,
      roles: response.roles as Role[]
    };
  }
}
