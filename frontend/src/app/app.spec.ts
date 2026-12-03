import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';
import { SessionService } from './core/auth/session.service';

describe('App shell', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  afterEach(() => TestBed.inject(HttpTestingController).verify());

  async function signIn(role: 'ORGANIZER' | 'ADMIN'): Promise<void> {
    const email = `${role.toLowerCase()}@cairn.example`;
    const pending = TestBed.inject(SessionService).signIn(email, 'abcd1234');
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login').flush({
      subject: email, displayName: role, roles: [role],
    });
    await pending;
  }

  function navLabels(fixture: ReturnType<typeof TestBed.createComponent<App>>): string[] {
    return Array.from(fixture.nativeElement.querySelectorAll('nav a') as NodeListOf<HTMLElement>).map((a) => a.textContent!.trim());
  }

  it('shows only public links to visitors', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toEqual(['Browse hikes', 'Register']);
  });

  it('shows organizer links to an organizer', async () => {
    await signIn('ORGANIZER');
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toContain('Create hike');
    expect(navLabels(fixture)).toContain('My organized hikes');
    expect(navLabels(fixture)).not.toContain('All hikes');
  });

  it('shows admin links to an administrator', async () => {
    await signIn('ADMIN');
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toContain('All hikes');
    expect(navLabels(fixture)).not.toContain('Create hike');
  });
});
