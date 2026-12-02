import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

export type AlertKind = 'success' | 'error' | 'warning' | 'info';

/** Inline message box. Errors are announced to screen readers immediately, others politely. */
@Component({
  selector: 'app-alert',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="alert" [class]="'alert alert--' + kind()" [attr.role]="kind() === 'error' ? 'alert' : 'status'">
      <div class="body"><ng-content /></div>
      @if (dismissible()) {
        <button type="button" class="close" (click)="dismissed.emit()" aria-label="Dismiss message">&times;</button>
      }
    </div>
  `,
  styles: `
    .alert { display: flex; gap: var(--space-3); align-items: flex-start; padding: var(--space-3) var(--space-4); border-radius: var(--radius-sm); border: 1px solid transparent; margin-bottom: var(--space-4); }
    .body { flex: 1; }
    .alert--success { background: var(--color-primary-soft); border-color: #b9d6bc; }
    .alert--error { background: var(--color-danger-soft); border-color: #f1b8b2; color: #5f1410; }
    .alert--warning { background: var(--color-warning-soft); border-color: #f0d79a; color: #4d3200; }
    .alert--info { background: var(--color-info-soft); border-color: #b5d0ea; color: #0f3556; }
    .close { background: none; border: none; font-size: 1.4rem; line-height: 1; cursor: pointer; color: inherit; padding: 0 var(--space-1); }
  `,
})
export class AlertComponent {
  readonly kind = input<AlertKind>('info');
  readonly dismissible = input(false);
  readonly dismissed = output<void>();
}
