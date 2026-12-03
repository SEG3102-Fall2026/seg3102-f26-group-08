import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../../app.routes';
import { SessionService } from '../../../core/auth/session.service';

describe('My sign-ups page', () => {
  const confirmed = {
    signUpId: 'signup-1', hikeId: 'hike-1', title: 'Pink Lake morning loop', trailName: 'Pink Lake Trail',
    startTime: '2030-06-15T09:00:00-04:00', registrationDeadline: '2030-06-14T09:00:00-04:00',
    status: 'CONFIRMED', waitlistPosition: null, hikeStatus: 'OPEN', detailsAvailable: true,
  };
  const waitlisted = {
    ...confirmed, signUpId: 'signup-2', hikeId: 'hike-2', title: 'Full hike',
    status: 'WAITLISTED', waitlistPosition: 2, hikeStatus: 'FULL',
  };
  const cancelled = {
    ...confirmed, signUpId: 'signup-3', hikeId: 'hike-3', title: 'Cancelled hike',
    status: 'CANCELLED', hikeStatus: 'CANCELLED', detailsAvailable: false,
  };
  const past = {
    ...confirmed, signUpId: 'signup-4', hikeId: 'hike-4', title: 'Past closed hike',
    startTime: '2020-06-15T09:00:00-04:00', registrationDeadline: '2020-06-14T09:00:00-04:00',
    hikeStatus: 'CLOSED', detailsAvailable: false,
  };
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => http.verify());

  async function login(subject = 'hiker@cairn.example', roles = ['HIKER']): Promise<void> {
    const pending = TestBed.inject(SessionService).signIn(subject, 'abcd1234');
    http.expectOne('/api/auth/login').flush({ subject, displayName: subject, roles });
    await pending;
    await harness.fixture.whenStable();
  }

  function element<T extends HTMLElement>(selector: string): T {
    return harness.routeNativeElement!.querySelector<T>(selector)!;
  }

  it('keeps the page behind the hiker route guard', async () => {
    await harness.navigateByUrl('/my-sign-ups');
    expect(TestBed.inject(Router).url).toBe('/sign-in-required');
    http.expectNone('/api/hikers/me/sign-ups');
    await login('admin@cairn.example', ['ADMIN']);
    await harness.navigateByUrl('/my-sign-ups');
    expect(TestBed.inject(Router).url).toBe('/forbidden');
    http.expectNone('/api/hikers/me/sign-ups');
  });

  it('loads saved registrations without a user selector and shows statuses positions and history', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    expect(harness.routeNativeElement!.textContent).toContain('Loading your sign-ups');
    const request = http.expectOne('/api/hikers/me/sign-ups');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.keys()).toEqual([]);
    request.flush([past, cancelled, confirmed, waitlisted]);
    await harness.fixture.whenStable();
    const content = harness.routeNativeElement!.textContent!;
    expect(content).toContain('Pink Lake morning loop');
    expect(content).toContain('Pink Lake Trail');
    expect(content).toContain('Confirmed');
    expect(content).toContain('Waitlisted');
    expect(content).toContain('Waitlist position: 2');
    expect(content).toContain('Cancelled hike');
    expect(content).toContain('Past closed hike');
    expect(content).toContain('Closed');
    const links = Array.from(harness.routeNativeElement!.querySelectorAll<HTMLAnchorElement>('[data-testid="view-hike"]'));
    expect(links.map((link) => link.getAttribute('href'))).toEqual(['/hikes/hike-1', '/hikes/hike-2']);
    expect(element<HTMLAnchorElement>('[data-testid="browse-hikes"]').getAttribute('href')).toBe('/');
  });

  it('keeps cancelled history and a new registration for the same hike as separate records', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([
      { ...confirmed, signUpId: 'old-signup', status: 'CANCELLED' }, confirmed,
    ]);
    await harness.fixture.whenStable();
    const cards = harness.routeNativeElement!.querySelectorAll('article');
    expect(cards.length).toBe(2);
    expect(cards[0].textContent).toContain('Cancelled');
    expect(cards[1].textContent).toContain('Confirmed');
  });

  it('provides an empty state with a way to browse hikes', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('No sign-ups yet');
    expect(element('article')).toBeNull();
    expect(element<HTMLAnchorElement>('[data-testid="browse-hikes"]').getAttribute('href')).toBe('/');
  });

  it('refreshes saved waitlist positions and blocks overlapping refreshes', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    const first = http.expectOne('/api/hikers/me/sign-ups');
    expect(element<HTMLButtonElement>('[data-testid="refresh"]').disabled).toBe(true);
    first.flush([waitlisted]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    await harness.fixture.whenStable();
    const refresh = http.expectOne('/api/hikers/me/sign-ups');
    expect(element<HTMLButtonElement>('[data-testid="refresh"]').disabled).toBe(true);
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    http.expectNone('/api/hikers/me/sign-ups');
    refresh.flush([{ ...waitlisted, waitlistPosition: 1 }]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('Waitlist position: 1');
    expect(harness.routeNativeElement!.textContent).not.toContain('Waitlist position: 2');
  });

  it('clears stale records on a failed refresh and lets the user retry', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    http.expectOne('/api/hikers/me/sign-ups').flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(element('[role="alert"]').textContent).toContain('Something went wrong');
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
    expect(harness.routeNativeElement!.textContent).not.toContain('No sign-ups yet');
    element<HTMLButtonElement>('[data-testid="retry"]').click();
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed]);
    await harness.fixture.whenStable();
    expect(element('[role="alert"]')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain(confirmed.title);
  });

  it('cancels the old account request and replaces data when the session account changes', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    const old = http.expectOne('/api/hikers/me/sign-ups');
    await login('dana@cairn.example');
    expect(old.cancelled).toBe(true);
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
    http.expectOne('/api/hikers/me/sign-ups').flush([{ ...waitlisted, title: 'Dana registration' }]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('Dana registration');
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
  });

  it('cancels pending reads and removes private data when signing out', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    const pending = http.expectOne('/api/hikers/me/sign-ups');
    const logout = TestBed.inject(SessionService).signOut();
    http.expectOne('/api/auth/logout').flush(null, { status: 204, statusText: 'No content' });
    await logout;
    await harness.fixture.whenStable();
    expect(pending.cancelled).toBe(true);
    http.expectNone('/api/hikers/me/sign-ups');
    expect(element('article')).toBeNull();
    expect(element<HTMLAnchorElement>('[data-testid="sign-in"]').getAttribute('href')).toBe('/login');
  });

  it('removes private data if the open session becomes an admin-only account', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed]);
    await harness.fixture.whenStable();
    await login('admin@cairn.example', ['ADMIN']);
    http.expectNone('/api/hikers/me/sign-ups');
    expect(element('article')).toBeNull();
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
    expect(harness.routeNativeElement!.textContent).toContain('A hiker account is required');
  });
});
