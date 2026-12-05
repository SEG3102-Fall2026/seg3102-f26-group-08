import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, startWith, Subject, Subscription, switchMap, tap } from 'rxjs';
import { readError } from '../../../core/api/api-error';
import { SessionService } from '../../../core/auth/session.service';
import { MySignUp } from '../../../core/models/hike.models';
import { HikeSignUpsService } from '../../../core/services/hike-sign-ups.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { DialogComponent } from '../../../shared/components/dialog.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';

@Component({
  selector: 'app-my-sign-ups',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink, AlertComponent, DialogComponent, PageHeaderComponent, StatusBadgeComponent],
  templateUrl: './my-sign-ups.component.html',
  styleUrl: './my-sign-ups.component.scss',
})
export class MySignUpsComponent {
  private readonly api = inject(HikeSignUpsService);
  private readonly refresh = new Subject<void>();
  private readonly destroyRef = inject(DestroyRef);
  private cancellationRequest?: Subscription;
  protected readonly pendingCancellation = signal<MySignUp | null>(null);
  protected readonly saving = signal(false);
  protected readonly cancellationError = signal<string | null>(null);
  protected readonly cancellationNotice = signal<string | null>(null);
  protected readonly session = inject(SessionService);
  protected readonly signUps = signal<MySignUp[]>([]);
  protected readonly showCancelled = signal(false);
  protected readonly hasCancelled = computed(() => this.signUps().some((signUp) => signUp.status === 'CANCELLED'));
  protected readonly visibleSignUps = computed(() => this.showCancelled()
    ? this.signUps() : this.signUps().filter((signUp) => signUp.status !== 'CANCELLED'));
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    toObservable(this.session.user)
      .pipe(
        tap(() => {
          this.cancellationRequest?.unsubscribe();
          this.pendingCancellation.set(null);
          this.saving.set(false);
          this.cancellationError.set(null);
          this.cancellationNotice.set(null);
          this.showCancelled.set(false);
        }),
        switchMap((user) => this.refresh.pipe(
          startWith(undefined),
          tap(() => {
            this.signUps.set([]);
            this.loading.set(true);
            this.loadError.set(null);
          }),
          switchMap(() => {
            if (!user?.roles.includes('HIKER')) return of([]);
            return this.api.mine().pipe(catchError((error) => {
              this.loadError.set(readError(error).message);
              return of([]);
            }));
          }),
        )),
        takeUntilDestroyed(),
      )
      .subscribe((signUps) => {
        this.signUps.set(signUps);
        this.loading.set(false);
      });
  }

  protected openCancellation(signUp: MySignUp): void {
    if (this.saving() || !this.session.hasRole('HIKER') || signUp.cancellationUnavailableReason !== null) return;
    this.cancellationError.set(null);
    this.cancellationNotice.set(null);
    this.pendingCancellation.set(signUp);
  }

  protected dismissCancellation(): void {
    // Dismissing a submitted dialog must not imply the server request was undone.
    this.pendingCancellation.set(null);
  }

  protected cancel(): void {
    const signUp = this.pendingCancellation();
    if (!signUp || this.saving() || !this.session.hasRole('HIKER')) return;
    this.saving.set(true);
    this.cancellationError.set(null);
    this.cancellationRequest = this.api.cancel(signUp.signUpId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.pendingCancellation.set(null);
          this.cancellationNotice.set(`Your sign-up for ${signUp.title} was cancelled.`);
          this.refresh.next();
        },
        error: (error) => {
          this.saving.set(false);
          this.cancellationError.set(readError(error).message);
        },
      });
  }

  protected load(): void {
    if (this.loading() || this.saving() || this.pendingCancellation()) return;
    this.cancellationError.set(null);
    this.refresh.next();
  }
}
