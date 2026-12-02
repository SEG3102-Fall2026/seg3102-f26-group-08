import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { Coordinates } from '../../core/models/hike.models';
import { DEFAULT_CENTER, MapHandle, MapProvider } from './map-provider';

/**
 * Draws a trail route with its starting point and, when given, the hike's meeting point.
 * With `pickable`, a click on the map emits the clicked position (used by the meeting point picker).
 * Talks only to MapProvider, never to a map library directly.
 */
@Component({
  selector: 'app-trail-map',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="map" #container [style.height.px]="height()" [class.pickable]="pickable()"
         role="img" [attr.aria-label]="ariaLabel()"></div>
    <ul class="legend">
      <li><span class="map-pin map-pin--start"></span> Trail starting point</li>
      @if (meetingPoint()) {
        <li><span class="map-pin map-pin--meeting"></span> Meeting point</li>
      }
      <li><span class="line"></span> Trail route</li>
    </ul>
  `,
  styles: `
    :host { display: block; }
    .map { width: 100%; border-radius: var(--radius-md); border: 1px solid var(--color-border); overflow: hidden; z-index: 0; }
    .map.pickable { cursor: crosshair; }
    .legend { display: flex; flex-wrap: wrap; gap: var(--space-4); list-style: none; margin: var(--space-2) 0 0; padding: 0; font-size: 0.85rem; color: var(--color-text-muted); }
    .legend li { display: inline-flex; align-items: center; gap: var(--space-2); }
    .legend .map-pin { display: inline-block; width: 12px; height: 12px; border-width: 2px; }
    .line { display: inline-block; width: 20px; height: 4px; background: #2f6b3a; border-radius: 2px; }
  `,
})
export class TrailMapComponent {
  readonly route = input<Coordinates[]>([]);
  readonly startingPoint = input<Coordinates | null>(null);
  readonly meetingPoint = input<Coordinates | null>(null);
  readonly pickable = input(false);
  readonly height = input(320);
  readonly trailName = input('');

  readonly pointPicked = output<Coordinates>();

  private readonly provider = inject(MapProvider);
  private readonly container = viewChild.required<ElementRef<HTMLElement>>('container');
  private readonly handle = signal<MapHandle | null>(null);
  private lastFittedRoute: Coordinates[] | null = null;

  protected readonly ariaLabel = () =>
    `Map of ${this.trailName() || 'the trail'}${this.meetingPoint() ? ' with the meeting point' : ''}`;

  constructor() {
    const destroyRef = inject(DestroyRef);

    afterNextRender(() => {
      const handle = this.provider.create(this.container().nativeElement, this.startingPoint() ?? DEFAULT_CENTER, 13);
      handle.onClick((point) => {
        if (this.pickable()) this.pointPicked.emit(point);
      });
      this.handle.set(handle);
      // The container may get its final size after first paint (cards, dialogs).
      setTimeout(() => handle.refreshSize(), 0);
      destroyRef.onDestroy(() => handle.destroy());
    });

    effect(() => {
      const handle = this.handle();
      if (!handle) return;
      const route = this.route();
      const start = this.startingPoint() ?? route[0] ?? null;
      const meeting = this.meetingPoint();

      handle.showRoute(route);
      if (start) handle.setMarker('start', start, 'Trail starting point');
      else handle.removeMarker('start');
      if (meeting) handle.setMarker('meeting', meeting, 'Meeting point');
      else handle.removeMarker('meeting');

      // Re-fit only when the route itself changes, so picking a point does not jump the view.
      if (route !== this.lastFittedRoute) {
        this.lastFittedRoute = route;
        handle.fitTo([...route, ...(meeting ? [meeting] : [])]);
      }
    });
  }
}
