import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../../app.routes';

// Exercise the real home route, component and HTTP service together.
describe('Browse hikes page', () => {
  const hike = {
    hikeId: 'hike-1', title: 'Pink Lake morning loop', description: 'An easy morning walk.',
    trailName: 'Pink Lake Trail', difficulty: 'BEGINNER', startTime: '2030-06-15T09:00:00',
    expectedDurationMinutes: 90, registrationDeadline: '2030-06-14T09:00:00',
    startingPoint: '45.46, -75.80', organizerName: 'Bea Organizer', remainingSpots: 3, eligible: false,
  };
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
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
