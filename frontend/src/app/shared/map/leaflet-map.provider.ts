import { Injectable } from '@angular/core';
import * as L from 'leaflet';
import { Coordinates } from '../../core/models/hike.models';
import { MapHandle, MapProvider, MarkerKind } from './map-provider';

/** Adapter: Leaflet with OpenStreetMap tiles. The only file in the app that imports Leaflet. */
@Injectable()
export class LeafletMapProvider extends MapProvider {
  create(container: HTMLElement, center: Coordinates, zoom: number): MapHandle {
    const map = L.map(container, { scrollWheelZoom: false }).setView(toLatLng(center), zoom);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(map);
    return new LeafletMapHandle(map);
  }
}

class LeafletMapHandle implements MapHandle {
  private route?: L.Polyline;
  private readonly markers = new Map<MarkerKind, L.Marker>();

  constructor(private readonly map: L.Map) {}

  showRoute(points: Coordinates[]): void {
    this.route?.remove();
    this.route = points.length
      ? L.polyline(points.map(toLatLng), { color: '#2f6b3a', weight: 4, opacity: 0.85 }).addTo(this.map)
      : undefined;
  }

  setMarker(kind: MarkerKind, point: Coordinates, label: string): void {
    const existing = this.markers.get(kind);
    if (existing) {
      existing.setLatLng(toLatLng(point)).setTooltipContent(label);
      return;
    }
    // A divIcon avoids Leaflet's default image icons, whose paths break under the Angular bundler.
    const size = kind === 'meeting' ? 22 : 18;
    const icon = L.divIcon({ className: '', html: `<div class="map-pin map-pin--${kind}"></div>`, iconSize: [size, size], iconAnchor: [size / 2, size / 2] });
    const marker = L.marker(toLatLng(point), { icon, title: label, keyboard: false })
      .bindTooltip(label, { direction: 'top', offset: [0, -size / 2] })
      .addTo(this.map);
    this.markers.set(kind, marker);
  }

  removeMarker(kind: MarkerKind): void {
    this.markers.get(kind)?.remove();
    this.markers.delete(kind);
  }

  fitTo(points: Coordinates[]): void {
    if (points.length === 0) return;
    if (points.length === 1) {
      this.map.setView(toLatLng(points[0]), 15);
      return;
    }
    this.map.fitBounds(L.latLngBounds(points.map(toLatLng)), { padding: [24, 24], maxZoom: 16 });
  }

  onClick(handler: (point: Coordinates) => void): void {
    this.map.on('click', (event: L.LeafletMouseEvent) =>
      handler({ latitude: round(event.latlng.lat), longitude: round(event.latlng.lng) }),
    );
  }

  refreshSize(): void {
    this.map.invalidateSize();
  }

  destroy(): void {
    this.map.remove();
  }
}

function toLatLng(point: Coordinates): L.LatLngTuple {
  return [point.latitude, point.longitude];
}

/** Six decimals is about 10 cm, plenty for a meeting point. */
function round(value: number): number {
  return Math.round(value * 1e6) / 1e6;
}
