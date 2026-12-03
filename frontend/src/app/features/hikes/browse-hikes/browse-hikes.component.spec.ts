import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../../app.routes';
import { SessionService } from '../../../core/auth/session.service';
import { MapProvider } from '../../../shared/map/map-provider';

// Exercise the real home route, component and HTTP service together.
describe('Browse hikes page', () => {
  const hike = {
    hikeId: 'hike-1', title: 'Pink Lake morning loop', description: 'An easy morning walk.',
    trailName: 'Pink Lake Trail', difficulty: 'BEGINNER', startTime: '2030-06-15T09:00:00',
    expectedDurationMinutes: 90, registrationDeadline: '2030-06-14T09:00:00',
    startingPoint: '45.46, -75.80', organizerName: 'Bea Organizer', remainingSpots: 3, eligible: false,
    trailId: 'trail-1', meetingPoint: { latitude: 45.4659, longitude: -75.8089 }, capacity: 5, status: 'OPEN',
  };
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting(),
        { provide: MapProvider, useValue: { create: () => ({
          showRoute() {}, setMarker() {}, removeMarker() {}, fitTo() {}, onClick() {}, refreshSize() {}, destroy() {},
        }) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create('/');
  });

  afterEach(() => http.verify());

  function element<T extends HTMLElement>(selector: string): T {
    return harness.routeNativeElement!.querySelector<T>(selector)!;
  }

  function setFilter(name: string, value: string): void {
    const field = element<HTMLInputElement | HTMLSelectElement>(`[name="${name}"]`);
    field.value = value;
    field.dispatchEvent(new Event(name === 'difficulty' ? 'change' : 'input', { bubbles: true }));
    harness.detectChanges();
  }

  function submit(): void {
    element<HTMLFormElement>('form').dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    harness.detectChanges();
  }

  it('loads the public list and renders hike information and remaining spaces', async () => {
    expect(harness.routeNativeElement!.textContent).toContain('Loading hikes');
    const request = http.expectOne('/api/hikes');
    expect(request.request.method).toBe('GET');
    request.flush([hike]);
    await harness.fixture.whenStable();
    const content = harness.routeNativeElement!.textContent!;
    expect(content).toContain('Pink Lake morning loop');
    expect(content).toContain('Pink Lake Trail');
    expect(content).toContain('Bea Organizer');
    expect(content).toContain('3 spots remaining');
    expect(content).toContain('Beginner');
    expect(content).toContain('1 h 30 min');
  });

  it('links each hike to its public detail page', async () => {
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element<HTMLAnchorElement>('article a').getAttribute('href')).toBe('/hikes/hike-1');
  });

  it('shows skill badges only for hikers and refreshes when their session changes', async () => {
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="skill-badge"]')).toBeNull();
    const login = TestBed.inject(SessionService).signIn('hiker@cairn.example', 'abcd1234');
    http.expectOne('/api/auth/login').flush({ subject: 'hiker@cairn.example', displayName: 'Alex', roles: ['HIKER'] });
    await login;
    await harness.fixture.whenStable();
    http.expectOne('/api/hikes').flush([{ ...hike, eligible: true }]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="skill-badge"]').textContent).toContain('Skill eligible');
    expect(harness.routeNativeElement!.textContent).toContain('Skill match only');
    submit();
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="skill-badge"]').textContent).toContain('Above your skill range');
    const logout = TestBed.inject(SessionService).signOut();
    http.expectOne('/api/auth/logout').flush({});
    await logout;
    await harness.fixture.whenStable();
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="skill-badge"]')).toBeNull();
  });

  it('opens the existing hike map on demand and can hide it', async () => {
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    const toggle = element<HTMLButtonElement>('[data-testid="toggle-map"]');
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    toggle.click();
    await harness.fixture.whenStable();
    http.expectOne('/api/trails/trail-1').flush({
      trailId: 'trail-1', name: 'Pink Lake Trail', difficulty: 'BEGINNER', openSeason: 'YEAR_ROUND',
      hikingPermitted: true, startingPoint: { latitude: 45.46, longitude: -75.8 },
      route: [{ latitude: 45.46, longitude: -75.8 }, { latitude: 45.47, longitude: -75.81 }],
    });
    await harness.fixture.whenStable();
    expect(element('[role="img"]').getAttribute('aria-label')).toContain('with the meeting point');
    toggle.click();
    await harness.fixture.whenStable();
    expect(element('app-hike-map')).toBeNull();
  });

  it('session refresh cancels stale results and preserves selected filters', async () => {
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    setFilter('trailName', 'pink');
    submit();
    const old = http.expectOne('/api/hikes?trailName=pink');
    const login = TestBed.inject(SessionService).signIn('admin@cairn.example', 'abcd1234');
    http.expectOne('/api/auth/login').flush({ subject: 'admin@cairn.example', displayName: 'Admin', roles: ['ADMIN'] });
    await login;
    await harness.fixture.whenStable();
    expect(old.cancelled).toBe(true);
    http.expectOne('/api/hikes?trailName=pink').flush([hike]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="skill-badge"]')).toBeNull();
  });

  it('sends combined named filters and clear restores an unfiltered request', async () => {
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    setFilter('trailName', '  pInK  ');
    setFilter('startDate', '2030-06-15');
    setFilter('difficulty', 'BEGINNER');
    submit();
    const request = http.expectOne((r) => r.url === '/api/hikes');
    expect(request.request.params.keys().sort()).toEqual(['difficulty', 'startDate', 'trailName']);
    expect(request.request.params.get('trailName')).toBe('pInK');
    expect(request.request.params.get('startDate')).toBe('2030-06-15');
    expect(request.request.params.get('difficulty')).toBe('BEGINNER');
    request.flush([hike]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="clear-filters"]').click();
    harness.detectChanges();
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element<HTMLInputElement>('[name="trailName"]').value).toBe('');
    expect(element<HTMLInputElement>('[name="startDate"]').value).toBe('');
    expect(element<HTMLSelectElement>('[name="difficulty"]').value).toBe('');
  });

  it('omits blank filters instead of sending invalid empty date and difficulty', async () => {
    http.expectOne('/api/hikes').flush([]);
    await harness.fixture.whenStable();
    setFilter('trailName', '   ');
    submit();
    http.expectOne('/api/hikes').flush([]);
    await harness.fixture.whenStable();
  });

  it('distinguishes empty results from full hikes', async () => {
    http.expectOne('/api/hikes').flush([{ ...hike, remainingSpots: 0 }]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('Full');
    expect(harness.routeNativeElement!.textContent).not.toContain('No hikes found');
    submit();
    http.expectOne('/api/hikes').flush([]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('No hikes found');
    expect(element('article')).toBeNull();
  });

  it('shows request errors and lets the visitor retry', async () => {
    http.expectOne('/api/hikes').flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(element('[role="alert"]').textContent).toContain('Something went wrong');
    expect(harness.routeNativeElement!.textContent).not.toContain('No hikes found');
    element<HTMLButtonElement>('[data-testid="retry"]').click();
    harness.detectChanges();
    http.expectOne('/api/hikes').flush([hike]);
    await harness.fixture.whenStable();
    expect(element('[role="alert"]')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain(hike.title);
  });

  it('prevents overlapping requests while loading so older results cannot overwrite newer results', async () => {
    const pending = http.expectOne('/api/hikes');
    expect(element<HTMLButtonElement>('button[type="submit"]').disabled).toBe(true);
    expect(element<HTMLButtonElement>('[data-testid="clear-filters"]').disabled).toBe(true);
    submit();
    http.expectNone('/api/hikes');
    pending.flush([hike]);
    await harness.fixture.whenStable();
    expect(element<HTMLButtonElement>('button[type="submit"]').disabled).toBe(false);
  });
});
