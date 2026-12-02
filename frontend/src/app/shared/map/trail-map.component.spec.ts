import { TestBed } from '@angular/core/testing';
import { Coordinates } from '../../core/models/hike.models';
import { MapHandle, MapProvider, MarkerKind } from './map-provider';
import { TrailMapComponent } from './trail-map.component';

/** A fake provider: proves components only depend on the MapProvider port, not on Leaflet. */
class FakeMapHandle implements MapHandle {
  route: Coordinates[] = [];
  markers = new Map<MarkerKind, Coordinates>();
  clickHandler?: (p: Coordinates) => void;
  showRoute(points: Coordinates[]) { this.route = points; }
  setMarker(kind: MarkerKind, point: Coordinates) { this.markers.set(kind, point); }
  removeMarker(kind: MarkerKind) { this.markers.delete(kind); }
  fitTo() {}
  onClick(handler: (p: Coordinates) => void) { this.clickHandler = handler; }
  refreshSize() {}
  destroy() {}
}

class FakeMapProvider extends MapProvider {
  handle = new FakeMapHandle();
  create(): MapHandle { return this.handle; }
}

describe('TrailMapComponent', () => {
  const route = [{ latitude: 45.46, longitude: -75.8 }, { latitude: 45.47, longitude: -75.81 }];
  let provider: FakeMapProvider;

  beforeEach(() => {
    provider = new FakeMapProvider();
    TestBed.configureTestingModule({ providers: [{ provide: MapProvider, useValue: provider }] });
  });

  it('draws the route, starting point and meeting point', async () => {
    const fixture = TestBed.createComponent(TrailMapComponent);
    fixture.componentRef.setInput('route', route);
    fixture.componentRef.setInput('meetingPoint', { latitude: 45.465, longitude: -75.805 });
    await fixture.whenStable();
    expect(provider.handle.route).toEqual(route);
    expect(provider.handle.markers.get('start')).toEqual(route[0]);
    expect(provider.handle.markers.get('meeting')).toEqual({ latitude: 45.465, longitude: -75.805 });
  });

  it('emits clicked points only when pickable', async () => {
    const fixture = TestBed.createComponent(TrailMapComponent);
    fixture.componentRef.setInput('route', route);
    const picked: Coordinates[] = [];
    fixture.componentInstance.pointPicked.subscribe((p) => picked.push(p));
    await fixture.whenStable();

    provider.handle.clickHandler!({ latitude: 1, longitude: 2 });
    expect(picked).toEqual([]);

    fixture.componentRef.setInput('pickable', true);
    await fixture.whenStable();
    provider.handle.clickHandler!({ latitude: 1, longitude: 2 });
    expect(picked).toEqual([{ latitude: 1, longitude: 2 }]);
  });
});
