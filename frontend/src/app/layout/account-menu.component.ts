import { ChangeDetectionStrategy, Component, ElementRef, HostListener, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { SessionService } from '../core/auth/session.service';

/**
 * Account chip in the header: initials, name and role, with a menu.
 * TEMPORARY (Person 3 skeleton): the menu switches between sample accounts.
 * Person 1: replace the sample list with Sign in / Sign out and keep the chip.
 */
@Component({
  selector: 'app-account-menu',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button type="button" class="chip" (click)="open.set(!open())" [attr.aria-expanded]="open()" aria-haspopup="menu">
      @if (session.user(); as user) {
        <span class="avatar" aria-hidden="true">{{ initials() }}</span>
        <span class="who">
          <span class="name">{{ name() }}</span>
          <span class="role">{{ roleLabel() }}</span>
        </span>
      } @else {
        <span class="avatar avatar--guest" aria-hidden="true">?</span>
        <span class="who"><span class="name">Visitor</span><span class="role">Signed out</span></span>
      }
      <svg class="caret" viewBox="0 0 20 20" width="16" height="16" aria-hidden="true"><path d="M5 7l5 6 5-6z" fill="currentColor" /></svg>
    </button>

    @if (open()) {
      <div class="menu" role="menu">
        <p class="menu-label">Switch account (dev only)</p>
        @for (user of sampleUsers; track user.subject) {
          <button type="button" role="menuitemradio" [attr.aria-checked]="session.user()?.subject === user.subject"
                  class="item" [class.current]="session.user()?.subject === user.subject" (click)="pick(user.subject)">
            <span class="avatar avatar--sm" aria-hidden="true">{{ initialsOf(user.displayName) }}</span>
            <span>{{ user.displayName }}</span>
          </button>
        }
        @if (session.isSignedIn()) {
          <hr />
          <button type="button" role="menuitem" class="item" (click)="pick(null)">Sign out</button>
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
    .avatar--sm { width: 26px; height: 26px; font-size: 0.7rem; }
    .who { display: flex; flex-direction: column; align-items: flex-start; line-height: 1.15; text-align: left; }
    .name { font-weight: 600; font-size: 0.9rem; }
    .role { font-size: 0.75rem; opacity: 0.8; }
    .caret { opacity: 0.8; }
    .menu {
      position: absolute; right: 0; top: calc(100% + 8px); min-width: 240px; z-index: 600;
      background: var(--color-surface); color: var(--color-text);
      border: 1px solid var(--color-border); border-radius: var(--radius-md);
      box-shadow: 0 12px 32px rgb(0 0 0 / 18%); padding: var(--space-2);
    }
    .menu-label { font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); margin: var(--space-1) var(--space-2) var(--space-2); }
    .item {
      display: flex; align-items: center; gap: var(--space-2); width: 100%;
      padding: var(--space-2); border: none; background: none; border-radius: var(--radius-sm);
      font: inherit; color: inherit; text-align: left; cursor: pointer;
    }
    .item:hover { background: var(--color-surface-muted); }
    .item.current { background: var(--color-primary-soft); font-weight: 600; }
    hr { border: none; border-top: 1px solid var(--color-border); margin: var(--space-2) 0; }
    @media (max-width: 520px) { .who { display: none; } .chip { padding-right: 6px; } }
  `,
})
export class AccountMenuComponent {
  protected readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly host = inject(ElementRef<HTMLElement>);

  protected readonly open = signal(false);
  protected readonly sampleUsers = SessionService.SAMPLE_USERS;

  protected readonly name = computed(() => this.session.user()?.displayName.replace(/\s*\(.*\)$/, '') ?? '');
  protected readonly initials = computed(() => this.initialsOf(this.name()));
  protected readonly roleLabel = computed(() => {
    if (this.session.hasRole('ADMIN')) return 'Administrator';
    if (this.session.hasRole('ORGANIZER')) return 'Organizer';
    return 'Hiker';
  });

  protected initialsOf(name: string): string {
    return name.replace(/\s*\(.*\)$/, '').split(/\s+/).map((p) => p[0] ?? '').join('').slice(0, 2).toUpperCase();
  }

  protected pick(subject: string | null): void {
    this.session.signInAs(subject);
    this.open.set(false);
    this.router.navigateByUrl('/');
  }

  @HostListener('document:click', ['$event'])
  protected onDocumentClick(event: MouseEvent): void {
    if (!this.host.nativeElement.contains(event.target as Node)) this.open.set(false);
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.open.set(false);
  }
}
