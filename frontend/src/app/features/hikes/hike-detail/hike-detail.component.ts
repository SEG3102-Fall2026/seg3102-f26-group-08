import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, combineLatest, of, startWith, Subject, switchMap, tap } from 'rxjs';
import { readError } from '../../../core/api/api-error';
import { SessionService } from '../../../core/auth/session.service';
import { BrowseHike } from '../../../core/models/hike.models';
import { BrowseHikesService } from '../../../core/services/browse-hikes.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';
import { HikeMapComponent } from '../../../shared/map/hike-map.component';
import { DifficultyPipe, DurationPipe } from '../../../shared/pipes/labels.pipe';

@Component({
  selector: 'app-hike-detail',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink, AlertComponent, PageHeaderComponent, StatusBadgeComponent,
    HikeMapComponent, DifficultyPipe, DurationPipe],
  templateUrl: './hike-detail.component.html',
  styleUrl: './hike-detail.component.scss',
})
export class HikeDetailComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(BrowseHikesService);
  private readonly retry = new Subject<void>();
  protected readonly session = inject(SessionService);
  protected readonly hike = signal<BrowseHike | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    combineLatest([this.route.paramMap, toObservable(this.session.user), this.retry.pipe(startWith(undefined))])
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
          this.hike.set(null);
        }),
        switchMap(([params]) => this.api.details(params.get('hikeId')!).pipe(
          catchError((error) => {
            const failure = readError(error);
            this.loadError.set(failure.status === 404
              ? 'This hike is not available for browsing. It may have started, closed or been cancelled.'
              : failure.message);
            return of(null);
          }),
        )),
        takeUntilDestroyed(),
      )
      .subscribe((hike) => {
        this.hike.set(hike);
        this.loading.set(false);
      });
  }

  protected load(): void {
    if (!this.loading()) this.retry.next();
  }
}
