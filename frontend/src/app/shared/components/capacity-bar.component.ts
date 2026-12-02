import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/** "6 of 12 spots filled" with a bar, plus the waitlist count. */
@Component({
  selector: 'app-capacity-bar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="text">
      <span><strong>{{ confirmed() }}</strong> of {{ capacity() }} spots filled</span>
      @if (waitlisted()) {
        <span class="wait">{{ waitlisted() }} on waitlist</span>
      }
    </div>
    <div class="track" role="progressbar" [attr.aria-valuenow]="confirmed()" aria-valuemin="0" [attr.aria-valuemax]="capacity()"
         [attr.aria-label]="confirmed() + ' of ' + capacity() + ' spots filled'">
      <div class="fill" [class.full]="percent() >= 100" [class.muted]="muted()" [style.width.%]="percent()"></div>
    </div>
  `,
  styles: `
    :host { display: block; }
    .text { display: flex; justify-content: space-between; gap: var(--space-2); font-size: 0.875rem; margin-bottom: 6px; }
    .wait { color: var(--color-warning); font-weight: 600; }
    .track { height: 8px; border-radius: 999px; background: var(--color-surface-muted); overflow: hidden; }
    .fill { height: 100%; border-radius: 999px; background: var(--color-primary); transition: width 200ms ease; }
    .fill.full { background: #d08a00; }
    .fill.muted { background: #a9b3a6; }
  `,
})
export class CapacityBarComponent {
  readonly confirmed = input.required<number>();
  readonly capacity = input.required<number>();
  readonly waitlisted = input(0);
  readonly muted = input(false);
  protected readonly percent = computed(() => (this.capacity() ? Math.min(100, (this.confirmed() / this.capacity()) * 100) : 0));
}
