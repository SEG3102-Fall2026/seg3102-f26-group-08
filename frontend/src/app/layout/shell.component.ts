import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SessionService } from '../core/auth/session.service';
import { NAV_ITEMS } from './nav-items';
import { AccountMenuComponent } from './account-menu.component';

/** App layout: header with brand and role-based nav, page content, footer. */
@Component({
  selector: 'app-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, AccountMenuComponent],
  templateUrl: './shell.component.html',
  styleUrl: './shell.component.scss',
})
export class ShellComponent {
  protected readonly session = inject(SessionService);
  private readonly router = inject(Router);

  protected readonly menuOpen = signal(false);

  protected readonly navItems = computed(() => {
    const signedIn = this.session.isSignedIn();
    return NAV_ITEMS.filter((item) => {
      if (item.signedOutOnly) return !signedIn;
      return !item.roles || this.session.hasRole(...item.roles);
    });
  });

  constructor() {
    this.router.events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe(() => this.menuOpen.set(false));
  }

}
