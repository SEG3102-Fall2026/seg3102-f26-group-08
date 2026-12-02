import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

const LABELS: Record<string, string> = {
  OPEN: 'Open',
  FULL: 'Full',
  CLOSED: 'Closed',
  CANCELLED: 'Cancelled',
  CONFIRMED: 'Confirmed',
  WAITLISTED: 'Waitlisted',
};

/** Coloured pill for hike and sign-up statuses. */
@Component({
  selector: 'app-status-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="badge" [class]="'badge badge--' + status().toLowerCase()">{{ label() }}</span>`,
  styles: `
    .badge { display: inline-block; padding: 2px 10px; border-radius: 999px; font-size: 0.8rem; font-weight: 700; letter-spacing: 0.02em; }
    .badge--open, .badge--confirmed { background: var(--color-primary-soft); color: var(--color-primary); }
    .badge--full, .badge--waitlisted { background: var(--color-warning-soft); color: var(--color-warning); }
    .badge--closed { background: var(--color-info-soft); color: var(--color-info); }
    .badge--cancelled { background: var(--color-danger-soft); color: var(--color-danger); }
  `,
})
export class StatusBadgeComponent {
  readonly status = input.required<string>();
  protected readonly label = computed(() => LABELS[this.status()] ?? this.status());
}
