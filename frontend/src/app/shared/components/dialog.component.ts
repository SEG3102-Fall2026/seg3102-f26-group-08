import { ChangeDetectionStrategy, Component, ElementRef, effect, input, output, viewChild } from '@angular/core';

/**
 * Modal built on the native <dialog> element (focus trapping, Escape to close, backdrop).
 * Open it by setting [open]; it emits (closed) when the user dismisses it.
 */
@Component({
  selector: 'app-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <dialog #dialog [attr.aria-labelledby]="titleId" (close)="closed.emit()">
      <h2 [id]="titleId">{{ heading() }}</h2>
      <ng-content />
    </dialog>
  `,
  styles: `
    dialog { border: none; border-radius: var(--radius-md); padding: var(--space-5); width: min(520px, calc(100vw - 32px)); box-shadow: 0 12px 40px rgb(0 0 0 / 25%); }
    dialog::backdrop { background: rgb(20 30 20 / 45%); }
  `,
})
export class DialogComponent {
  private static nextId = 0;
  readonly heading = input.required<string>();
  readonly open = input(false);
  readonly closed = output<void>();

  protected readonly titleId = `dialog-title-${DialogComponent.nextId++}`;
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const element = this.dialog().nativeElement;
      if (this.open() && !element.open) element.showModal?.();
      if (!this.open() && element.open) element.close();
    });
  }
}
