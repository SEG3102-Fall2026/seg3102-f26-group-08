import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  computed,
  inject,
  signal
} from '@angular/core';
import { Router } from '@angular/router';
import { SessionService } from '../core/auth/session.service';

@Component({
  selector: 'app-account-menu',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button
      type="button"
      class="chip"
      (click)="open.set(!open())"
      [attr.aria-expanded]="open()"
      aria-haspopup="menu"
    >
      @if (session.user(); as user) {
        <span class="avatar" aria-hidden="true">{{ initials() }}</span>
        <span class="who">
          <span class="name">{{ name() }}</span>
          <span class="role">{{ roleLabel() }}</span>
        </span>
      } @else {
        <span class="avatar avatar--guest" aria-hidden="true">?</span>
        <span class="who">
          <span class="name">Visitor</span>
          <span class="role">Signed out</span>
        </span>
      }

      <svg class="caret" viewBox="0 0 20 20" width="16" height="16" aria-hidden="true">
        <path d="M5 7l5 6 5-6z" fill="currentColor" />
      </svg>
    </button>

    @if (open()) {
      <div class="menu" role="menu">
        @if (session.isSignedIn()) {
          <p class="menu-label">Account</p>

          <p class="account-email">{{ session.user()?.subject }}</p>

          <button type="button" role="menuitem" class="item" (click)="signOut()">
            Sign out
          </button>
        } @else {
          <p class="menu-label">Sign in</p>

          <form (submit)="signIn($event)">
            <label for="login-email">Email</label>
            <input
              id="login-email"
              type="email"
              autocomplete="username"
              required
              [value]="email()"
              (input)="email.set($any($event.target).value)"
            />

            <label for="login-password">Password</label>
            <input
              id="login-password"
              type="password"
              autocomplete="current-password"
              required
              [value]="password()"
              (input)="password.set($any($event.target).value)"
            />

            @if (error()) {
              <p class="error" role="alert">{{ error() }}</p>
            }

            <button
              type="submit"
              class="item login-button"
              [disabled]="loading()"
            >
              {{ loading() ? 'Signing in...' : 'Sign in' }}
            </button>
          </form>
        }
      </div>
    }
  `,

  styles: `
    :host { position: relative; display: inline-block; }

    .chip {
      display: inline-flex; align-items: center; gap: var(--space-2);
      padding: 4px 10px 4px 4px; border-radius: 999px; cursor: pointer; font: inherit;
      background: rgb(255 255 255 / 12%); border: 1px solid rgb(255 255 255 / 25%); color: #fff;
    }

    .chip:hover { background: rgb(255 255 255 / 20%); }

    .avatar {
      display: inline-flex; align-items: center; justify-content: center; flex: none;
      width: 32px; height: 32px; border-radius: 50%;
      background: #f2b705; color: #2b2100; font-weight: 700; font-size: 0.8rem;
    }

    .avatar--guest { background: rgb(255 255 255 / 25%); color: #fff; }

    .who {
      display: flex; flex-direction: column; align-items: flex-start;
      line-height: 1.15; text-align: left;
    }

    .name { font-weight: 600; font-size: 0.9rem; }
    .role { font-size: 0.75rem; opacity: 0.8; }
    .caret { opacity: 0.8; }

    .menu {
      position: absolute; right: 0; top: calc(100% + 8px); min-width: 260px;
      z-index: 600; background: var(--color-surface); color: var(--color-text);
      border: 1px solid var(--color-border); border-radius: var(--radius-md);
      box-shadow: 0 12px 32px rgb(0 0 0 / 18%); padding: var(--space-3);
    }

    .menu-label {
      font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.04em;
      color: var(--color-text-muted); margin: var(--space-1) var(--space-2) var(--space-2);
    }

    .account-email {
      font-size: 0.85rem; padding: 0 var(--space-2);
      overflow-wrap: anywhere;
    }

    form { display: flex; flex-direction: column; gap: var(--space-2); padding: var(--space-1); }

    label { font-size: 0.85rem; font-weight: 600; }

    input {
      width: 100%; box-sizing: border-box; padding: 9px;
      border: 1px solid var(--color-border); border-radius: var(--radius-sm);
      background: var(--color-surface); color: var(--color-text); font: inherit;
    }

    .item {
      display: flex; align-items: center; gap: var(--space-2); width: 100%;
      padding: var(--space-2); border: none; background: none;
      border-radius: var(--radius-sm); font: inherit; color: inherit;
      text-align: left; cursor: pointer;
    }

    .item:hover { background: var(--color-surface-muted); }
    .item:disabled { opacity: 0.6; cursor: wait; }
    .login-button { justify-content: center; background: var(--color-primary-soft); font-weight: 600; }

    .error { color: #c62828; font-size: 0.85rem; margin: 0; }

    @media (max-width: 520px) {
      .who { display: none; }
      .chip { padding-right: 6px; }
    }
  `
})
export class AccountMenuComponent {
  protected readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly host = inject(ElementRef<HTMLElement>);

  protected readonly open = signal(false);
  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly error = signal('');
  protected readonly loading = signal(false);

  protected readonly name = computed(
    () => this.session.user()?.displayName ?? ''
  );

  protected readonly initials = computed(
    () => this.initialsOf(this.name())
  );

  protected readonly roleLabel = computed(() => {
    if (this.session.hasRole('ADMIN')) return 'Administrator';
    if (this.session.hasRole('ORGANIZER')) return 'Organizer';
    return 'Hiker';
  });

  protected initialsOf(name: string): string {
    return name
      .split(/\s+/)
      .map((part) => part[0] ?? '')
      .join('')
      .slice(0, 2)
      .toUpperCase();
  }

  protected async signIn(event: Event): Promise<void> {
    event.preventDefault();

    if (this.loading()) return;

    this.loading.set(true);
    this.error.set('');

    try {
      await this.session.signIn(this.email().trim(), this.password());

      this.password.set('');
      this.open.set(false);
      await this.router.navigateByUrl('/');
    } catch {
      this.error.set('Invalid email or password.');
    } finally {
      this.loading.set(false);
    }
  }

  protected async signOut(): Promise<void> {
    try {
      await this.session.signOut();
    } finally {
      this.open.set(false);
      await this.router.navigateByUrl('/');
    }
  }

  @HostListener('document:click', ['$event'])
  protected onDocumentClick(event: MouseEvent): void {
    if (!this.host.nativeElement.contains(event.target as Node)) {
      this.open.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.open.set(false);
  }
}
