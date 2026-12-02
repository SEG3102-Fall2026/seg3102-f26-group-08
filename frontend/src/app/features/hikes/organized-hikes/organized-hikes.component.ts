import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { readError } from '../../../core/api/api-error';
import { HikeSummary } from '../../../core/models/hike.models';
import { HikeService } from '../../../core/services/hike.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';
import { HikeMapComponent } from '../../../shared/map/hike-map.component';
import { DifficultyPipe, DurationPipe } from '../../../shared/pipes/labels.pipe';
import { CapacityBarComponent } from '../../../shared/components/capacity-bar.component';
import { CancelHikeDialogComponent } from '../cancel-hike-dialog/cancel-hike-dialog.component';

/** "My organized hikes": the signed-in organizer's hikes, each with a cancel button and an optional map. */
@Component({
  selector: 'app-organized-hikes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterLink, DatePipe, NgTemplateOutlet, PageHeaderComponent, AlertComponent, StatusBadgeComponent,
    HikeMapComponent, CancelHikeDialogComponent, CapacityBarComponent, DifficultyPipe, DurationPipe,
  ],
  templateUrl: './organized-hikes.component.html',
  styleUrl: './organized-hikes.component.scss',
})
export class OrganizedHikesComponent {
  private readonly hikesApi = inject(HikeService);

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly flash = signal<string | null>(inject(Router).currentNavigation()?.extras.state?.['flash'] ?? history.state?.flash ?? null);
  protected readonly toCancel = signal<HikeSummary | null>(null);
  protected readonly openMaps = signal<ReadonlySet<string>>(new Set());

  protected readonly upcoming = computed(() => this.hikes().filter((h) => h.status !== 'CANCELLED'));
  protected readonly cancelled = computed(() => this.hikes().filter((h) => h.status === 'CANCELLED'));
  protected readonly totals = computed(() =>
    this.upcoming().reduce(
      (sum, h) => ({ confirmed: sum.confirmed + h.signUps.confirmed, waitlisted: sum.waitlisted + h.signUps.waitlisted }),
      { confirmed: 0, waitlisted: 0 },
    ),
  );

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.hikesApi.organized().subscribe({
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
    const next = new Set(this.openMaps());
    if (next.has(hikeId)) next.delete(hikeId);
    else next.add(hikeId);
    this.openMaps.set(next);
  }

  protected onCancelled(updated: HikeSummary): void {
    this.hikes.update((list) => list.map((h) => (h.hikeId === updated.hikeId ? updated : h)));
    this.toCancel.set(null);
    if (this.openMaps().has(updated.hikeId)) this.toggleMap(updated.hikeId);
    const n = updated.signUps.cancelled;
    const detail = n === 0 ? 'It had no sign-ups.' : `${n} sign-up${n === 1 ? ' was' : 's were'} cancelled and ${n === 1 ? 'the hiker was' : 'each hiker was'} emailed.`;
    this.flash.set(`"${updated.title}" was cancelled. ${detail}`);
  }
}
