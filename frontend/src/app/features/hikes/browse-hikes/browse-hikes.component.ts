import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, combineLatest, of, startWith, Subject, switchMap, tap } from 'rxjs';
import { SessionService } from '../../../core/auth/session.service';
import { HikeMapComponent } from '../../../shared/map/hike-map.component';
import { FormsModule } from '@angular/forms';
import { readError } from '../../../core/api/api-error';
import { BrowseHike, SkillLevel } from '../../../core/models/hike.models';
import { BrowseHikesService } from '../../../core/services/browse-hikes.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { DifficultyPipe, DurationPipe } from '../../../shared/pipes/labels.pipe';

@Component({
  selector: 'app-browse-hikes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, DatePipe, RouterLink, PageHeaderComponent, AlertComponent, DifficultyPipe, DurationPipe, HikeMapComponent],
  templateUrl: './browse-hikes.component.html',
  styleUrl: './browse-hikes.component.scss',
})
export class BrowseHikesComponent {
  private readonly api = inject(BrowseHikesService);
  private readonly reload = new Subject<void>();
  protected readonly session = inject(SessionService);
  protected readonly openMaps = signal<ReadonlySet<string>>(new Set());

  protected readonly hikes = signal<BrowseHike[]>([]);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected filters: { trailName: string; startDate: string; difficulty: SkillLevel | '' } = {
    trailName: '', startDate: '', difficulty: '',
  };

  constructor() {
    combineLatest([this.reload.pipe(startWith(undefined)), toObservable(this.session.user)])
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
          this.openMaps.set(new Set());
        }),
        switchMap(() => this.api.browse({ ...this.filters, difficulty: this.filters.difficulty || undefined }).pipe(
          catchError((error) => {
            this.loadError.set(readError(error).message);
            return of([]);
          }),
        )),
        takeUntilDestroyed(),
      )
      .subscribe((hikes) => {
        this.hikes.set(hikes);
        this.loading.set(false);
      });
  }

  protected load(): void {
    if (!this.loading()) this.reload.next();
  }

  protected toggleMap(hikeId: string): void {
    const next = new Set(this.openMaps());
    if (next.has(hikeId)) next.delete(hikeId);
    else next.add(hikeId);
    this.openMaps.set(next);
  }

  protected clearFilters(): void {
    if (this.loading()) return;
    this.filters = { trailName: '', startDate: '', difficulty: '' };
    this.load();
  }
}
