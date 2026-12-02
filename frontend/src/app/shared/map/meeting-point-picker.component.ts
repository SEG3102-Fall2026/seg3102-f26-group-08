import { ChangeDetectionStrategy, Component, input, model } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { Coordinates, Trail } from '../../core/models/hike.models';
import { TrailMapComponent } from './trail-map.component';

/**
 * Bonus: hiking map. Lets the organizer click the map to choose where the group meets.
 * `value` is null when the trail's starting point is used as the meeting point.
 */
@Component({
  selector: 'app-meeting-point-picker',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TrailMapComponent, DecimalPipe],
  template: `
    <p class="hint" id="meeting-point-help">
      Click the map to set where the group meets. If you do not pick a point, the group meets at the trail's starting point.
    </p>
    <app-trail-map
      [route]="trail().route"
      [startingPoint]="trail().startingPoint"
      [meetingPoint]="value()"
      [trailName]="trail().name"
      [pickable]="true"
      [height]="340"
      (pointPicked)="value.set($event)"
      aria-describedby="meeting-point-help" />
    <div class="row status" aria-live="polite">
      @if (value(); as point) {
        <span>Meeting point: {{ point.latitude | number: '1.4-6' }}, {{ point.longitude | number: '1.4-6' }}</span>
        <button type="button" class="btn btn-sm" (click)="value.set(null)">Use trail starting point</button>
      } @else {
        <span class="muted">
          Meeting at the trail's starting point
          ({{ trail().startingPoint.latitude | number: '1.4-6' }}, {{ trail().startingPoint.longitude | number: '1.4-6' }})
        </span>
      }
    </div>
  `,
  styles: `
    .hint { color: var(--color-text-muted); font-size: 0.875rem; margin-bottom: var(--space-2); }
    .status { margin-top: var(--space-2); }
  `,
})
export class MeetingPointPickerComponent {
  readonly trail = input.required<Trail>();
  readonly value = model<Coordinates | null>(null);
}
