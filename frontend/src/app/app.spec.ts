import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { App } from './app';
import { SessionService } from './core/auth/session.service';

describe('App shell', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()],
    }).compileComponents();
  });

  function navLabels(fixture: ReturnType<typeof TestBed.createComponent<App>>): string[] {
    return Array.from(fixture.nativeElement.querySelectorAll('nav a') as NodeListOf<HTMLElement>).map((a) => a.textContent!.trim());
  }

  it('shows only public links to visitors', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toEqual(['Browse hikes', 'Register']);
  });

  it('shows organizer links to an organizer', async () => {
    TestBed.inject(SessionService).signInAs('organizer@cairn.example');
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toContain('Create hike');
    expect(navLabels(fixture)).toContain('My organized hikes');
    expect(navLabels(fixture)).not.toContain('All hikes');
  });

  it('shows admin links to an administrator', async () => {
    TestBed.inject(SessionService).signInAs('admin@cairn.example');
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(navLabels(fixture)).toContain('All hikes');
    expect(navLabels(fixture)).not.toContain('Create hike');
  });
});
