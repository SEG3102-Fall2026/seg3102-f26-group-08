import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { readError } from '../../../core/api/api-error';
import { HikeSummary } from '../../../core/models/hike.models';
import { HikeService } from '../../../core/services/hike.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { DialogComponent } from '../../../shared/components/dialog.component';

/**
 * Cancel Hike confirmation, used by "My organized hikes" and the administrator view.
 * Asks for the reason the domain requires, then calls POST /api/hikes/{id}/cancel.
 */
@Component({
  selector: 'app-cancel-hike-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DialogComponent, AlertComponent, ReactiveFormsModule, DatePipe],
  template: `
    <app-dialog heading="Cancel this hike?" [open]="!!hike()" (closed)="close()">
      @if (hike(); as h) {
        <p>
          <strong>{{ h.title }}</strong> on {{ h.trailName }},
          {{ h.startTime | date: 'EEE MMM d, y, h:mm a' }}.
        </p>
        <p>
          Cancelling is permanent. {{ affected() }} active sign-up{{ affected() === 1 ? '' : 's' }}
          ({{ h.signUps.confirmed }} confirmed, {{ h.signUps.waitlisted }} waitlisted) will be cancelled
          and each hiker will get an email with your reason.
        </p>

        @if (error()) {
          <app-alert kind="error">{{ error() }}</app-alert>
        }

        <form [formGroup]="form" (ngSubmit)="submit(h)" class="stack">
          <div class="field">
            <label for="cancel-reason">Reason for cancelling</label>
            <textarea id="cancel-reason" [formControl]="reason" maxlength="500"
                      aria-describedby="cancel-reason-hint" [attr.aria-invalid]="showReasonError()"></textarea>
            <span class="hint" id="cancel-reason-hint">Hikers see this reason in their email.</span>
            @if (showReasonError()) {
              <span class="error">Enter a reason for the cancellation.</span>
            }
          </div>
          <div class="row actions">
            <button type="button" class="btn" (click)="close()" [disabled]="saving()">Keep hike</button>
            <button type="submit" class="btn btn-danger" [disabled]="saving()">
              {{ saving() ? 'Cancelling...' : 'Cancel hike' }}
            </button>
          </div>
        </form>
      }
    </app-dialog>
  `,
  styles: `
    .actions { justify-content: flex-end; }
  `,
})
export class CancelHikeDialogComponent {
  readonly hike = input<HikeSummary | null>(null);
  readonly cancelled = output<HikeSummary>();
  readonly dismissed = output<void>();

  private readonly hikes = inject(HikeService);
  protected readonly reason = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] });
  // Binding the form to a FormGroup makes Angular handle submit, so the browser never does a full-page submit.
  protected readonly form = new FormGroup({ reason: this.reason });
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  private readonly submitted = signal(false);

  protected readonly affected = computed(() => {
    const h = this.hike();
    return h ? h.signUps.confirmed + h.signUps.waitlisted : 0;
  });

  constructor() {
    // Start clean every time the dialog opens for a hike.
    effect(() => {
      this.hike();
      this.reason.reset('');
      this.error.set(null);
      this.submitted.set(false);
    });
  }

  protected showReasonError(): boolean {
    return this.reason.invalid && (this.reason.touched || this.submitted());
  }

  protected submit(hike: HikeSummary): void {
    this.submitted.set(true);
    if (this.reason.invalid) return;
    this.saving.set(true);
    this.error.set(null);
    this.hikes.cancel(hike.hikeId, this.reason.value.trim()).subscribe({
      next: (updated) => {
        this.saving.set(false);
        this.cancelled.emit(updated);
      },
      error: (err) => {
        this.saving.set(false);
        const readable = readError(err);
        this.error.set(readable.fieldErrors['reason'] ?? readable.message);
      },
    });
  }

  protected close(): void {
    if (!this.saving()) this.dismissed.emit();
  }
}
