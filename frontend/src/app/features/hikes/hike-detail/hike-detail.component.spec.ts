import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../../app.routes';
import { SessionService } from '../../../core/auth/session.service';
import { BrowseHike, Trail } from '../../../core/models/hike.models';
import { MapProvider } from '../../../shared/map/map-provider';

// Only the external map-rendering port is replaced; real routes, HTTP, session and map components run.
describe('Hike details page', () => {
  const hike: BrowseHike = {
    hikeId: 'hike-1', title: 'Pink Lake morning loop', description: 'An easy morning walk.',
    trailName: 'Pink Lake Trail', difficulty: 'BEGINNER', startTime: '2030-06-15T09:00:00',
    expectedDurationMinutes: 90, registrationDeadline: '2030-06-14T09:00:00',
    startingPoint: '45.46, -75.80', organizerName: 'Bea Organizer', remainingSpots: 3, eligible: false,
    trailId: 'trail-1', meetingPoint: { latitude: 45.4659, longitude: -75.8089 }, capacity: 5, status: 'OPEN',
  };
  const trail: Trail = {
    trailId: 'trail-1', name: 'Pink Lake Trail', difficulty: 'BEGINNER', openSeason: 'YEAR_ROUND',
    hikingPermitted: true, startingPoint: { latitude: 45.46, longitude: -75.8 },
    route: [{ latitude: 45.46, longitude: -75.8 }, { latitude: 45.47, longitude: -75.81 }],
  };
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let handle: { showRoute: ReturnType<typeof vi.fn>; setMarker: ReturnType<typeof vi.fn>; removeMarker: ReturnType<typeof vi.fn>;
    fitTo: ReturnType<typeof vi.fn>; onClick: ReturnType<typeof vi.fn>; refreshSize: ReturnType<typeof vi.fn>; destroy: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    handle = { showRoute: vi.fn(), setMarker: vi.fn(), removeMarker: vi.fn(), fitTo: vi.fn(),
      onClick: vi.fn(), refreshSize: vi.fn(), destroy: vi.fn() };
    TestBed.configureTestingModule({ providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting(),
      { provide: MapProvider, useValue: { create: () => handle } },
    ] });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => http.verify());

  function element<T extends HTMLElement>(selector: string): T {
    return harness.routeNativeElement!.querySelector<T>(selector)!;
  }

  async function loadMap(): Promise<void> {
    await harness.fixture.whenStable();
    http.expectOne('/api/trails/trail-1').flush(trail);
    await harness.fixture.whenStable();
  }

  async function login(roles: string[]): Promise<void> {
    const pending = TestBed.inject(SessionService).signIn('test@cairn.example', 'abcd1234');
    http.expectOne('/api/auth/login').flush({ subject: 'test@cairn.example', displayName: 'Test', roles });
    await pending;
    await harness.fixture.whenStable();
  }

  it('loads public details and draws the trail route and chosen meeting point', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    expect(harness.routeNativeElement!.textContent).toContain('Loading hike');
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await loadMap();
    const content = harness.routeNativeElement!.textContent!;
    expect(content).toContain('Pink Lake morning loop');
    expect(content).toContain('Bea Organizer');
    expect(content).toContain('3 of 5 spots remaining');
    expect(element<HTMLAnchorElement>('[data-testid="sign-in"]').getAttribute('href')).toBe('/login');
    expect(element('[data-testid="skill-badge"]')).toBeNull();
    expect(handle.showRoute).toHaveBeenCalledWith(trail.route);
    expect(handle.setMarker).toHaveBeenCalledWith('meeting', hike.meetingPoint, 'Meeting point');
  });

  it('uses the trail starting point when no meeting point was selected', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    http.expectOne('/api/hikes/hike-1').flush({ ...hike, meetingPoint: null });
    await loadMap();
    expect(handle.setMarker).toHaveBeenCalledWith('start', trail.startingPoint, 'Trail starting point');
    expect(handle.setMarker).not.toHaveBeenCalledWith('meeting', expect.anything(), expect.anything());
    expect(harness.routeNativeElement!.textContent).toContain('Meet at the trail starting point');
  });

  it('refreshes skill eligibility on session changes and never treats it as registration permission', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    const visitor = http.expectOne('/api/hikes/hike-1');
    await login(['HIKER']);
    expect(visitor.cancelled).toBe(true);
    http.expectOne('/api/hikes/hike-1').flush({ ...hike, eligible: true });
    await loadMap();
    expect(element('[data-testid="skill-badge"]').textContent).toContain('Skill eligible');
    expect(harness.routeNativeElement!.textContent).toContain('Skill match only');
    const logout = TestBed.inject(SessionService).signOut();
    http.expectOne('/api/auth/logout').flush({});
    await logout;
    await harness.fixture.whenStable();
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await harness.fixture.whenStable();
    expect(element('[role="img"]')).not.toBeNull();
    expect(element('[data-testid="skill-badge"]')).toBeNull();
    expect(element('[data-testid="sign-in"]')).not.toBeNull();
  });

  it('keeps above-skill hikes visible to hikers but does not badge admin accounts', async () => {
    await login(['HIKER']);
    await harness.navigateByUrl('/hikes/hike-1');
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await loadMap();
    expect(element('[data-testid="skill-badge"]').textContent).toContain('Above your skill range');
    expect(harness.routeNativeElement!.textContent).toContain(hike.title);
    await login(['ADMIN']);
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await harness.fixture.whenStable();
    expect(element('[role="img"]')).not.toBeNull();
    expect(element('[data-testid="skill-badge"]')).toBeNull();
  });

  it('shows an unavailable message and a way back for a missing hike', async () => {
    await harness.navigateByUrl('/hikes/missing');
    http.expectOne('/api/hikes/missing').flush({}, { status: 404, statusText: 'Not found' });
    await harness.fixture.whenStable();
    expect(element('[role="alert"]').textContent).toContain('not available for browsing');
    expect(element<HTMLAnchorElement>('[data-testid="back-to-browse"]').getAttribute('href')).toBe('/');
    expect(element('app-hike-map')).toBeNull();
  });

  it('retries request failures without displaying stale details', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    http.expectOne('/api/hikes/hike-1').flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(element('[role="alert"]').textContent).toContain('Something went wrong');
    element<HTMLButtonElement>('[data-testid="retry"]').click();
    await harness.fixture.whenStable();
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await loadMap();
    expect(element('[role="alert"]')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain(hike.title);
  });

  it('keeps details usable when the map trail cannot be loaded', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    http.expectOne('/api/hikes/hike-1').flush(hike);
    await harness.fixture.whenStable();
    http.expectOne('/api/trails/trail-1').flush({}, { status: 503, statusText: 'Unavailable' });
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('The trail map is not available');
    expect(harness.routeNativeElement!.textContent).toContain(hike.title);
  });

  it('reloads a reused detail route and cancels requests for the previous hike', async () => {
    await harness.navigateByUrl('/hikes/hike-1');
    const old = http.expectOne('/api/hikes/hike-1');
    await harness.navigateByUrl('/hikes/hike-2');
    expect(old.cancelled).toBe(true);
    http.expectOne('/api/hikes/hike-2').flush({ ...hike, hikeId: 'hike-2', title: 'Second hike' });
    await loadMap();
    expect(harness.routeNativeElement!.textContent).toContain('Second hike');
    expect(harness.routeNativeElement!.textContent).not.toContain('Pink Lake morning loop');
  });
});
