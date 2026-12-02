import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { PageHeaderComponent } from '../../shared/components/page-header.component';

/**
 * Stand-in for a page a teammate has not built yet. Each route that uses it says who owns it
 * (route data: title, owner). Replace the route's loadComponent with the real page.
 */
@Component({
  selector: 'app-placeholder',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PageHeaderComponent],
  template: `
    <app-page-header [title]="data['title'] ?? 'Coming soon'" />
    <div class="card">
      <p>{{ data['message'] ?? 'This page is not built yet.' }}</p>
      @if (data['owner']) {
        <p class="muted">Owner: {{ data['owner'] }}</p>
      }
    </div>
  `,
})
export class PlaceholderComponent {
  protected readonly data = inject(ActivatedRoute).snapshot.data;
}
