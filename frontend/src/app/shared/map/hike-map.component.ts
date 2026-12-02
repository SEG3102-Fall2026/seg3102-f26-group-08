import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { Coordinates, Trail } from '../../core/models/hike.models';
import { TrailService } from '../../core/services/trail.service';
import { TrailMapComponent } from './trail-map.component';

type LoadState = { status: 'loading' } | { status: 'error' } | { status: 'ready'; trail: Trail };

/**
 * Bonus: hiking map. Self-contained map of one hike: loads the trail route by id and shows the meeting point.
 * For Person 4's Browse Hikes and hike detail pages:
 *   <app-hike-map [trailId]="hike.trailId" [meetingPoint]="hike.meetingPoint" />
 * Leave meetingPoint unset (or null) to show only the trail's starting point.
 */
@Component({
  selector: 'app-hike-map',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TrailMapComponent],
  template: `
    @switch (state().status) {
      @case ('loading') {
        <div class="placeholder" [style.height.px]="height()">Loading map...</div>
      }
      @case ('error') {
        <div class="placeholder" [style.height.px]="height()">The trail map is not available right now.</div>
      }
      @case ('ready') {
        <app-trail-map
          [route]="trail()!.route"
          [startingPoint]="trail()!.startingPoint"
          [meetingPoint]="meetingPoint() ?? null"
          [trailName]="trail()!.name"
          [height]="height()" />
      }
    }
  `,
  styles: `
    :host { display: block; }
    .placeholder { display: flex; align-items: center; justify-content: center; border-radius: var(--radius-md); background: var(--color-surface-muted); color: var(--color-text-muted); }
  `,
})
export class HikeMapComponent {
  readonly trailId = input.required<string>();
  readonly meetingPoint = input<Coordinates | null | undefined>(null);
  readonly height = input(260);

  private readonly trails = inject(TrailService);

  protected readonly state = toSignal(
    toObservable(this.trailId).pipe(
      switchMap((id) =>
        this.trails.trail(id).pipe(
          map((trail): LoadState => ({ status: 'ready', trail })),
          startWith<LoadState>({ status: 'loading' }),
          catchError(() => of<LoadState>({ status: 'error' })),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } as LoadState },
  );

  protected readonly trail = computed(() => {
    const state = this.state();
    return state.status === 'ready' ? state.trail : null;
  });
}
