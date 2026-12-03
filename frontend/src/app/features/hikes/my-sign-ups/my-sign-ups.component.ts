import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, combineLatest, of, startWith, Subject, switchMap, tap } from 'rxjs';
import { readError } from '../../../core/api/api-error';
import { SessionService } from '../../../core/auth/session.service';
import { MySignUp } from '../../../core/models/hike.models';
import { HikeSignUpsService } from '../../../core/services/hike-sign-ups.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge.component';

@Component({
  selector: 'app-my-sign-ups',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink, AlertComponent, PageHeaderComponent, StatusBadgeComponent],
  templateUrl: './my-sign-ups.component.html',
  styleUrl: './my-sign-ups.component.scss',
})
export class MySignUpsComponent {
  private readonly api = inject(HikeSignUpsService);
  private readonly refresh = new Subject<void>();
  protected readonly session = inject(SessionService);
  protected readonly signUps = signal<MySignUp[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    combineLatest([this.refresh.pipe(startWith(undefined)), toObservable(this.session.user)])
      .pipe(
        tap(() => {
          this.signUps.set([]);
          this.loading.set(true);
          this.loadError.set(null);
        }),
        switchMap(([, user]) => {
          if (!user?.roles.includes('HIKER')) return of([]);
          return this.api.mine().pipe(catchError((error) => {
            this.loadError.set(readError(error).message);
            return of([]);
          }));
        }),
        takeUntilDestroyed(),
      )
      .subscribe((signUps) => {
        this.signUps.set(signUps);
        this.loading.set(false);
      });
  }

  protected load(): void {
    if (!this.loading()) this.refresh.next();
  }
}
