import { Coordinates } from '../../core/models/hike.models';

/**
 * Bonus: hiking map. Port between the app and whatever map library draws the map.
 * Components only talk to MapProvider and MapHandle. The Leaflet + OpenStreetMap adapter is the only
 * file that imports a map library, so switching to another provider means writing one new adapter
 * and changing the provider line in app.config.ts. Nothing in the domain or application layers knows about maps.
 */
export type MarkerKind = 'start' | 'meeting';

export interface MapHandle {
  /** Draws (or replaces) the trail route as a line. */
  showRoute(points: Coordinates[]): void;
  /** Places (or moves) the marker of that kind. */
  setMarker(kind: MarkerKind, point: Coordinates, label: string): void;
  removeMarker(kind: MarkerKind): void;
  /** Zooms so every given point is visible. */
  fitTo(points: Coordinates[]): void;
  /** Called with the clicked position; used by the meeting point picker. */
  onClick(handler: (point: Coordinates) => void): void;
  /** Recomputes the map size after its container was shown or resized. */
  refreshSize(): void;
  destroy(): void;
}

export abstract class MapProvider {
  abstract create(container: HTMLElement, center: Coordinates, zoom: number): MapHandle;
}

/** Ottawa, used when there is nothing to show yet. */
export const DEFAULT_CENTER: Coordinates = { latitude: 45.4215, longitude: -75.6972 };
