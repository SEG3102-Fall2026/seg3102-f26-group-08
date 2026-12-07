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
    cancellationUnavailableReason: null,
  };
  const waitlisted = {
    ...confirmed, signUpId: 'signup-2', hikeId: 'hike-2', title: 'Full hike',
    status: 'WAITLISTED', waitlistPosition: 2, hikeStatus: 'FULL',
  };
  const cancelled = {
    ...confirmed, signUpId: 'signup-3', hikeId: 'hike-3', title: 'Cancelled hike',
    status: 'CANCELLED', hikeStatus: 'CANCELLED', detailsAvailable: false,
    cancellationUnavailableReason: 'This sign-up has already been cancelled.',
  };
  const past = {
    ...confirmed, signUpId: 'signup-4', hikeId: 'hike-4', title: 'Past closed hike',
    startTime: '2020-06-15T09:00:00-04:00', registrationDeadline: '2020-06-14T09:00:00-04:00',
    hikeStatus: 'CLOSED', detailsAvailable: false,
    cancellationUnavailableReason: 'Sign-ups for this hike can no longer be cancelled.',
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

  async function showRegistration(): Promise<void> {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed]);
    await harness.fixture.whenStable();
  }

  async function openCancellation(): Promise<void> {
    element<HTMLButtonElement>('[data-testid="cancel-sign-up"]').click();
    await harness.fixture.whenStable();
  }

  it('offers cancellation only when permitted and explains deadline and closed-hike restrictions', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([
      confirmed, waitlisted, cancelled, past,
      { ...confirmed, signUpId: 'late-signup', title: 'Deadline passed',
        cancellationUnavailableReason: 'The registration deadline has passed.' },
    ]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.querySelectorAll('[data-testid="cancel-sign-up"]').length).toBe(2);
    expect(harness.routeNativeElement!.textContent).toContain('The registration deadline has passed.');
    expect(harness.routeNativeElement!.textContent).toContain('Sign-ups for this hike can no longer be cancelled.');
  });

  it('requires confirmation and lets the hiker keep the registration without a write', async () => {
    await showRegistration();
    await openCancellation();
    expect(element('dialog').textContent).toContain(confirmed.title);
    expect(element('dialog').textContent).toContain('end of the waitlist');
    http.expectNone('/api/sign-ups/signup-1/cancel');
    element<HTMLButtonElement>('[data-testid="keep-sign-up"]').click();
    await harness.fixture.whenStable();
    expect(element('[data-testid="confirm-cancel"]')).toBeNull();
    http.expectNone('/api/sign-ups/signup-1/cancel');
    expect(element('article').textContent).toContain('Confirmed');
  });

  it('submits once and reloads saved cancelled history without removing the registration', async () => {
    await showRegistration();
    await openCancellation();
    const button = element<HTMLButtonElement>('[data-testid="confirm-cancel"]');
    button.click();
    await harness.fixture.whenStable();
    const request = http.expectOne('/api/sign-ups/signup-1/cancel');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({});
    expect(button.disabled).toBe(true);
    expect(element<HTMLButtonElement>('[data-testid="refresh"]').disabled).toBe(true);
    expect(element<HTMLButtonElement>('[data-testid="keep-sign-up"]').disabled).toBe(true);
    button.click();
    http.expectNone('/api/sign-ups/signup-1/cancel');
    request.flush(null, { status: 204, statusText: 'No content' });
    await harness.fixture.whenStable();
    const refresh = http.expectOne('/api/hikers/me/sign-ups');
    expect(harness.routeNativeElement!.textContent).toContain('Your sign-up for Pink Lake morning loop was cancelled.');
    refresh.flush([{ ...confirmed, status: 'CANCELLED', cancellationUnavailableReason: 'This sign-up has already been cancelled.' }]);
    await harness.fixture.whenStable();
    expect(element('article')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain('No active sign-ups');
    element<HTMLButtonElement>('[data-testid="toggle-history"]').click();
    await harness.fixture.whenStable();
    expect(element('article').textContent).toContain('Cancelled');
    expect(element('[data-testid="cancel-sign-up"]')).toBeNull();
    expect(element('[data-testid="confirm-cancel"]')).toBeNull();
    expect(element<HTMLButtonElement>('[data-testid="refresh"]').disabled).toBe(false);
  });

  it('retains successful cancellation feedback if the follow-up read fails and retries only the read', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    http.expectOne('/api/sign-ups/signup-1/cancel').flush(null, { status: 204, statusText: 'No content' });
    http.expectOne('/api/hikers/me/sign-ups').flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('Your sign-up for Pink Lake morning loop was cancelled.');
    expect(element('[role="alert"]').textContent).toContain('Something went wrong');
    expect(element('article')).toBeNull();
    element<HTMLButtonElement>('[data-testid="retry"]').click();
    http.expectOne('/api/hikers/me/sign-ups').flush([]);
    http.expectNone('/api/sign-ups/signup-1/cancel');
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('No sign-ups yet');
  });

  it('shows a server rejection in the dialog and can refresh the newly unavailable action', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    http.expectOne('/api/sign-ups/signup-1/cancel').flush({ message: 'The registration deadline has passed.' },
      { status: 409, statusText: 'Conflict' });
    await harness.fixture.whenStable();
    expect(element('dialog [role="alert"]').textContent).toContain('The registration deadline has passed.');
    expect(element<HTMLButtonElement>('[data-testid="confirm-cancel"]').disabled).toBe(false);
    expect(element('article').textContent).toContain('Confirmed');
    element<HTMLButtonElement>('[data-testid="keep-sign-up"]').click();
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    http.expectOne('/api/hikers/me/sign-ups').flush([
      { ...confirmed, cancellationUnavailableReason: 'The registration deadline has passed.' },
    ]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="cancel-sign-up"]')).toBeNull();
  });

  it('can retry a failed cancellation without falsely claiming success', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    http.expectOne('/api/sign-ups/signup-1/cancel').flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(element('dialog [role="alert"]').textContent).toContain('Something went wrong');
    expect(harness.routeNativeElement!.textContent).not.toContain('was cancelled.');
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    http.expectOne('/api/sign-ups/signup-1/cancel').flush(null, { status: 204, statusText: 'No content' });
    http.expectOne('/api/hikers/me/sign-ups').flush([]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('was cancelled.');
  });

  it('continues reporting the result if Escape closes the dialog during submission', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    const request = http.expectOne('/api/sign-ups/signup-1/cancel');
    element('dialog').dispatchEvent(new Event('close'));
    await harness.fixture.whenStable();
    expect(element('[data-testid="confirm-cancel"]')).toBeNull();
    expect(request.cancelled).toBe(false);
    expect(element<HTMLButtonElement>('[data-testid="cancel-sign-up"]').disabled).toBe(true);
    expect(element<HTMLButtonElement>('[data-testid="refresh"]').disabled).toBe(true);
    request.flush({}, { status: 500, statusText: 'Server error' });
    await harness.fixture.whenStable();
    expect(element('[role="alert"]').textContent).toContain('Something went wrong');
    expect(element<HTMLButtonElement>('[data-testid="cancel-sign-up"]').disabled).toBe(false);
  });

  it('clears the cancellation and private feedback when accounts switch during submission', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    const old = http.expectOne('/api/sign-ups/signup-1/cancel');
    await login('dana@cairn.example');
    expect(old.cancelled).toBe(true);
    expect(element('[data-testid="confirm-cancel"]')).toBeNull();
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
    http.expectOne('/api/hikers/me/sign-ups').flush([{ ...waitlisted, title: 'Dana registration' }]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('Dana registration');
    expect(harness.routeNativeElement!.textContent).not.toContain('was cancelled.');
  });

  it('clears and unsubscribes a submitted cancellation on logout', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    const old = http.expectOne('/api/sign-ups/signup-1/cancel');
    const logout = TestBed.inject(SessionService).signOut();
    http.expectOne('/api/auth/logout').flush(null, { status: 204, statusText: 'No content' });
    await logout;
    await harness.fixture.whenStable();
    expect(old.cancelled).toBe(true);
    expect(element('[data-testid="confirm-cancel"]')).toBeNull();
    expect(element('article')).toBeNull();
    expect(harness.routeNativeElement!.textContent).not.toContain(confirmed.title);
    http.expectNone('/api/hikers/me/sign-ups');
  });

  it('unsubscribes a submitted cancellation when leaving the page', async () => {
    await showRegistration();
    await openCancellation();
    element<HTMLButtonElement>('[data-testid="confirm-cancel"]').click();
    const old = http.expectOne('/api/sign-ups/signup-1/cancel');
    await harness.navigateByUrl('/login');
    expect(old.cancelled).toBe(true);
    http.expectNone('/api/hikers/me/sign-ups');
  });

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
    expect(content).not.toContain('Cancelled hike');
    expect(content).toContain('3 registrations');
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
      { ...confirmed, signUpId: 'old-signup', status: 'CANCELLED',
        cancellationUnavailableReason: 'This sign-up has already been cancelled.' }, confirmed,
    ]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.querySelectorAll('article').length).toBe(1);
    expect(element('article').textContent).toContain('Confirmed');
    const toggle = element<HTMLButtonElement>('[data-testid="toggle-history"]');
    expect(toggle.textContent).toContain('Show cancellation history');
    expect(toggle.getAttribute('aria-pressed')).toBe('false');
    toggle.click();
    await harness.fixture.whenStable();
    const cards = harness.routeNativeElement!.querySelectorAll('article');
    expect(cards.length).toBe(2);
    expect(cards[0].textContent).toContain('Cancelled');
    expect(cards[1].textContent).toContain('Confirmed');
    expect(harness.routeNativeElement!.textContent).toContain('2 registrations');
    expect(toggle.textContent).toContain('Hide cancellation history');
    expect(toggle.getAttribute('aria-pressed')).toBe('true');
    toggle.click();
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.querySelectorAll('article').length).toBe(1);
    http.expectNone('/api/hikers/me/sign-ups');
  });

  it('can reveal repeated cancellations when no active registrations remain', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([
      cancelled, { ...cancelled, signUpId: 'another-cancelled-registration' },
    ]);
    await harness.fixture.whenStable();
    expect(element('article')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain('No active sign-ups');
    expect(harness.routeNativeElement!.textContent).not.toContain('No sign-ups yet');
    element<HTMLButtonElement>('[data-testid="toggle-history"]').click();
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.querySelectorAll('article').length).toBe(2);
    expect(harness.routeNativeElement!.textContent).toContain('2 registrations');
    expect(element('[data-testid="cancel-sign-up"]')).toBeNull();
  });

  it('keeps the selected history view when refreshing saved records', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed, cancelled]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="toggle-history"]').click();
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="refresh"]').click();
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed, cancelled]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.querySelectorAll('article').length).toBe(2);
    expect(element('[data-testid="toggle-history"]').textContent).toContain('Hide cancellation history');
  });

  it('resets cancelled history to hidden when switching accounts', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([confirmed, cancelled]);
    await harness.fixture.whenStable();
    element<HTMLButtonElement>('[data-testid="toggle-history"]').click();
    await harness.fixture.whenStable();
    await login('dana@cairn.example');
    http.expectOne('/api/hikers/me/sign-ups').flush([
      { ...waitlisted, title: 'Dana active' }, { ...cancelled, title: 'Dana cancelled' },
    ]);
    await harness.fixture.whenStable();
    expect(element('[data-testid="toggle-history"]').textContent).toContain('Show cancellation history');
    expect(harness.routeNativeElement!.querySelectorAll('article').length).toBe(1);
    expect(element('article').textContent).toContain('Dana active');
    expect(harness.routeNativeElement!.textContent).not.toContain('Dana cancelled');
  });

  it('provides an empty state with a way to browse hikes', async () => {
    await login();
    await harness.navigateByUrl('/my-sign-ups');
    http.expectOne('/api/hikers/me/sign-ups').flush([]);
    await harness.fixture.whenStable();
    expect(harness.routeNativeElement!.textContent).toContain('No sign-ups yet');
    expect(element('[data-testid="toggle-history"]')).toBeNull();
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
