import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { readError } from '../../../core/api/api-error';
import { HikeSummary } from '../../../core/models/hike.models';
import { HikeService } from '../../../core/services/hike.service';
import { JobResult, ScheduledJobsService } from '../../../core/services/scheduled-jobs.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';

type Job = 'close' | 'remind';

/**
 * Administrator page to run the two scheduled jobs by hand for one hike.
 * The server runs them automatically every minute; the domain rules decide whether a manual run is allowed.
 */
@Component({
  selector: 'app-scheduled-jobs',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, PageHeaderComponent, AlertComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="Scheduled jobs"
      subtitle="Hikes close automatically when their registration deadline passes, and reminders go out 24 hours before the start. Run either job now for one hike."
    />

    @if (result(); as r) {
      <app-alert [kind]="r.performed ? 'success' : 'error'" [dismissible]="true" (dismissed)="result.set(null)">
        {{ r.message }}
      </app-alert>
    }

    @if (loading()) {
      <p class="muted" aria-live="polite">Loading hikes...</p>
    } @else if (loadError()) {
      <app-alert kind="error">{{ loadError() }} <button type="button" class="btn-link" (click)="load()">Try again</button></app-alert>
    } @else {
      <p class="muted" aria-live="polite">{{ hikes().length }} hikes</p>
      <div class="table-wrap card flush">
        <table class="data">
          <caption class="sr-only">Hikes and their scheduled jobs</caption>
          <thead>
            <tr>
              <th scope="col">Hike</th>
              <th scope="col">Start</th>
              <th scope="col">Registration deadline</th>
              <th scope="col">Confirmed</th>
              <th scope="col">Status</th>
              <th scope="col"><span class="sr-only">Actions</span></th>
            </tr>
          </thead>
          <tbody>
            @for (hike of hikes(); track hike.hikeId) {
              <tr>
                <td>
                  <strong>{{ hike.title }}</strong><br />
                  <span class="muted">{{ hike.trailName }}</span>
                </td>
                <td>{{ hike.startTime | date: 'MMM d, y, h:mm a' }}</td>
                <td>{{ hike.registrationDeadline | date: 'MMM d, y, h:mm a' }}</td>
                <td>{{ hike.signUps.confirmed }}/{{ hike.capacity }}</td>
                <td><app-status-badge [status]="hike.status" /></td>
                <td class="actions">
                  <button type="button" class="btn btn-sm" [disabled]="busy() !== null" (click)="run('close', hike)">
                    {{ busy() === hike.hikeId + ':close' ? 'Closing...' : 'Close now' }}
                  </button>
                  <button type="button" class="btn btn-sm" [disabled]="busy() !== null" (click)="run('remind', hike)">
                    {{ busy() === hike.hikeId + ':remind' ? 'Sending...' : 'Send reminder' }}
                  </button>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="6" class="muted">There are no hikes yet.</td></tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
  styles: `
    .flush { padding: 0; overflow: hidden; }
    .actions { white-space: nowrap; text-align: right; }
    .actions .btn + .btn { margin-left: var(--space-2); }
  `,
})
export class ScheduledJobsComponent {
  private readonly hikesApi = inject(HikeService);
  private readonly jobs = inject(ScheduledJobsService);

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly result = signal<JobResult | null>(null);
  /** "hikeId:job" while a request is running. */
  protected readonly busy = signal<string | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.hikesApi.all().subscribe({
      next: (hikes) => {
        this.hikes.set(hikes);
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(readError(err).message);
        this.loading.set(false);
      },
    });
  }

  protected run(job: Job, hike: HikeSummary): void {
    this.busy.set(`${hike.hikeId}:${job}`);
    this.result.set(null);
    const call = job === 'close' ? this.jobs.closeHike(hike.hikeId) : this.jobs.sendReminder(hike.hikeId);
    call.subscribe({
      next: (r) => {
        this.result.set(r);
        this.busy.set(null);
        if (r.performed && job === 'close') this.refreshQuietly();
      },
      error: (err) => {
        this.result.set({ hikeId: hike.hikeId, action: job === 'close' ? 'CLOSE_HIKE' : 'SEND_REMINDER', performed: false, message: readError(err).message });
        this.busy.set(null);
      },
    });
  }

  /** Reload the list so the new status shows, keeping the result message. */
  private refreshQuietly(): void {
    this.hikesApi.all().subscribe({ next: (hikes) => this.hikes.set(hikes) });
  }
}
