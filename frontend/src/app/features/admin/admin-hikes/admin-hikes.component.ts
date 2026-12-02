import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { readError } from '../../../core/api/api-error';
import { HikeStatus, HikeSummary } from '../../../core/models/hike.models';
import { HikeService } from '../../../core/services/hike.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';
import { HikeMapComponent } from '../../../shared/map/hike-map.component';
import { CancelHikeDialogComponent } from '../../hikes/cancel-hike-dialog/cancel-hike-dialog.component';

/** Administrator view of every hike, to cancel any of them. */
@Component({
  selector: 'app-admin-hikes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, FormsModule, PageHeaderComponent, AlertComponent, StatusBadgeComponent, HikeMapComponent, CancelHikeDialogComponent],
  template: `
    <app-page-header title="All hikes" subtitle="Every hike in the club. Administrators can cancel any hike that has not started." />

    @if (flash()) {
      <app-alert kind="success" [dismissible]="true" (dismissed)="flash.set(null)">{{ flash() }}</app-alert>
    }

    <div class="card filters row">
      <div class="field grow">
        <label for="admin-search">Search</label>
        <input id="admin-search" type="search" placeholder="Title, trail or organizer" [ngModel]="search()" (ngModelChange)="search.set($event)" />
      </div>
      <div class="field">
        <label for="admin-status">Status</label>
        <select id="admin-status" [ngModel]="status()" (ngModelChange)="status.set($event)">
          <option value="">All statuses</option>
          <option value="OPEN">Open</option>
          <option value="FULL">Full</option>
          <option value="CLOSED">Closed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>
    </div>

    @if (loading()) {
      <p class="muted" aria-live="polite">Loading hikes...</p>
    } @else if (loadError()) {
      <app-alert kind="error">{{ loadError() }} <button type="button" class="btn-link" (click)="load()">Try again</button></app-alert>
    } @else {
      <p class="muted" aria-live="polite">{{ filtered().length }} of {{ hikes().length }} hikes</p>
      <div class="table-wrap card flush">
        <table class="data">
          <caption class="sr-only">All hikes</caption>
          <thead>
            <tr>
              <th scope="col">Hike</th>
              <th scope="col">Organizer</th>
              <th scope="col">Start</th>
              <th scope="col">Sign-ups</th>
              <th scope="col">Status</th>
              <th scope="col"><span class="sr-only">Actions</span></th>
            </tr>
          </thead>
          <tbody>
            @for (hike of filtered(); track hike.hikeId) {
              <tr>
                <td>
                  <strong>{{ hike.title }}</strong><br />
                  <span class="muted">{{ hike.trailName }}</span>
                  @if (hike.cancellationReason) {
                    <br /><span class="muted">Reason: {{ hike.cancellationReason }}</span>
                  }
                </td>
                <td>{{ hike.organizerName }}</td>
                <td>{{ hike.startTime | date: 'MMM d, y, h:mm a' }}</td>
                <td>
                  {{ hike.signUps.confirmed }}/{{ hike.capacity }} confirmed<br />
                  <span class="muted">{{ hike.signUps.waitlisted }} waitlisted · {{ hike.signUps.cancelled }} cancelled</span>
                </td>
                <td><app-status-badge [status]="hike.status" /></td>
                <td class="actions">
                  @if (hike.status !== 'CANCELLED') {
                    <button type="button" class="btn btn-sm" (click)="toggleMap(hike.hikeId)" [attr.aria-expanded]="mapFor() === hike.hikeId">
                      {{ mapFor() === hike.hikeId ? 'Hide map' : 'Map' }}
                    </button>
                  }
                  @if (hike.cancellable) {
                    <button type="button" class="btn btn-sm btn-danger" (click)="toCancel.set(hike)">Cancel</button>
                  }
                </td>
              </tr>
              @if (mapFor() === hike.hikeId && hike.status !== 'CANCELLED') {
                <tr class="map-row">
                  <td colspan="6">
                    <app-hike-map [trailId]="hike.trailId" [meetingPoint]="hike.meetingPointIsTrailStart ? null : hike.meetingPoint" />
                  </td>
                </tr>
              }
            } @empty {
              <tr><td colspan="6" class="muted">No hikes match.</td></tr>
            }
          </tbody>
        </table>
      </div>
    }

    <app-cancel-hike-dialog [hike]="toCancel()" (cancelled)="onCancelled($event)" (dismissed)="toCancel.set(null)" />
  `,
  styles: `
    .filters { gap: var(--space-4); margin-bottom: var(--space-4); align-items: flex-end; padding: var(--space-4); }
    .grow { flex: 1; min-width: 220px; }
    .flush { padding: 0; overflow: hidden; }
    .actions { white-space: nowrap; text-align: right; }
    .actions .btn + .btn { margin-left: var(--space-2); }
    .map-row td { background: var(--color-surface-muted); }
  `,
})
export class AdminHikesComponent {
  private readonly hikesApi = inject(HikeService);

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly flash = signal<string | null>(null);
  protected readonly toCancel = signal<HikeSummary | null>(null);
  protected readonly mapFor = signal<string | null>(null);
  protected readonly search = signal('');
  protected readonly status = signal<HikeStatus | ''>('');

  protected readonly filtered = computed(() => {
    const term = this.search().trim().toLowerCase();
    const status = this.status();
    return this.hikes().filter(
      (h) =>
        (!status || h.status === status) &&
        (!term || [h.title, h.trailName, h.organizerName].some((v) => v.toLowerCase().includes(term))),
    );
  });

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

  protected toggleMap(hikeId: string): void {
    this.mapFor.update((current) => (current === hikeId ? null : hikeId));
  }

  protected onCancelled(updated: HikeSummary): void {
    this.hikes.update((list) => list.map((h) => (h.hikeId === updated.hikeId ? updated : h)));
    this.toCancel.set(null);
    if (this.mapFor() === updated.hikeId) this.mapFor.set(null);
    const n = updated.signUps.cancelled;
    const detail = n === 0 ? 'It had no sign-ups.' : `${n} sign-up${n === 1 ? ' was' : 's were'} cancelled and ${n === 1 ? 'the hiker was' : 'each hiker was'} emailed.`;
    this.flash.set(`"${updated.title}" was cancelled. ${detail}`);
  }
}
