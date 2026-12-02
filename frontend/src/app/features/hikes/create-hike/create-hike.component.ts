import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { catchError, map, of, startWith } from 'rxjs';
import { readError } from '../../../core/api/api-error';
import { Coordinates, CreateHikeRequest, Trail } from '../../../core/models/hike.models';
import { HikeService } from '../../../core/services/hike.service';
import { TrailService } from '../../../core/services/trail.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { MeetingPointPickerComponent } from '../../../shared/map/meeting-point-picker.component';
import { DifficultyPipe, DurationPipe, SeasonPipe } from '../../../shared/pipes/labels.pipe';
import { deadlineWindowValidator, futureValidator, parseLocal, seasonAllows } from './create-hike.validators';

/** Create Hike (organizer). Difficulty and starting point come from the chosen trail and are shown read-only. */
@Component({
  selector: 'app-create-hike',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule, RouterLink, DatePipe, PageHeaderComponent, AlertComponent,
    MeetingPointPickerComponent, DifficultyPipe, SeasonPipe, DurationPipe,
  ],
  templateUrl: './create-hike.component.html',
  styleUrl: './create-hike.component.scss',
})
export class CreateHikeComponent {
  private readonly fb = inject(FormBuilder);
  private readonly hikes = inject(HikeService);
  private readonly router = inject(Router);

  protected readonly trailsState = toSignal(
    inject(TrailService).permittedTrails().pipe(
      map((trails) => ({ loading: false, error: false, trails })),
      startWith({ loading: true, error: false, trails: [] as Trail[] }),
      catchError(() => of({ loading: false, error: true, trails: [] as Trail[] })),
    ),
    { initialValue: { loading: true, error: false, trails: [] as Trail[] } },
  );

  protected readonly form = this.fb.nonNullable.group(
    {
      trailId: ['', Validators.required],
      title: ['', [Validators.required, Validators.maxLength(120), Validators.pattern(/\S/)]],
      description: ['', [Validators.required, Validators.maxLength(2000), Validators.pattern(/\S/)]],
      startTime: ['', [Validators.required, futureValidator()]],
      durationHours: [3, [Validators.required, Validators.min(0), Validators.max(24)]],
      durationMinutes: [0, [Validators.required, Validators.min(0), Validators.max(59)]],
      /** Days before the start that sign-ups close, or 'custom' to pick a date. Fills registrationDeadline. */
      closeOption: ['3'],
      registrationDeadline: ['', [Validators.required, futureValidator()]],
      capacity: [12, [Validators.required, Validators.min(1), Validators.max(100)]],
    },
    { validators: deadlineWindowValidator },
  );

  protected readonly meetingPoint = signal<Coordinates | null>(null);
  protected readonly submitting = signal(false);
  protected readonly submitted = signal(false);
  protected readonly serverError = signal<string | null>(null);
  protected readonly serverFieldErrors = signal<Record<string, string>>({});

  protected readonly value = toSignal(this.form.valueChanges.pipe(startWith(this.form.getRawValue())), {
    initialValue: this.form.getRawValue(),
  });

  protected readonly selectedTrail = computed(() => {
    const id = this.value().trailId;
    return this.trailsState().trails.find((t) => t.trailId === id) ?? null;
  });

  protected readonly totalMinutes = computed(() => (this.value().durationHours ?? 0) * 60 + (this.value().durationMinutes ?? 0));

  /** Shown before submit when the trail is closed on the chosen date (the backend would reject it). */
  protected readonly outOfSeason = computed(() => {
    const trail = this.selectedTrail();
    const start = parseLocal(this.value().startTime);
    return !!trail && !!start && !seasonAllows(trail.openSeason, start);
  });

  protected readonly minDateTime = toLocalInputValue(new Date());

  protected readonly closeOptions = [
    { value: '1', label: '1 day before the hike' },
    { value: '2', label: '2 days before the hike' },
    { value: '3', label: '3 days before the hike' },
    { value: '7', label: '1 week before the hike' },
    { value: '14', label: '2 weeks before the hike (earliest allowed)' },
    { value: 'custom', label: 'Pick a date and time' },
  ];

  /** Earliest and latest allowed custom deadline: from 14 days before the start (or now) up to the start. */
  protected readonly customRange = computed(() => {
    const start = parseLocal(this.value().startTime);
    if (!start) return { min: this.minDateTime, max: '' };
    const earliest = new Date(start);
    earliest.setDate(earliest.getDate() - 14);
    const min = earliest > new Date() ? earliest : new Date();
    return { min: toLocalInputValue(min), max: toLocalInputValue(start) };
  });

  /** Plain-language description of when sign-ups close, shown under the choice. */
  protected readonly deadlineSummary = computed(() => {
    const start = parseLocal(this.value().startTime);
    const deadline = parseLocal(this.value().registrationDeadline);
    if (!start || !deadline) return null;
    const ms = start.getTime() - deadline.getTime();
    const days = Math.floor(ms / 86_400_000);
    const hours = Math.round((ms % 86_400_000) / 3_600_000);
    const gap = days > 0 ? `${days} day${days === 1 ? '' : 's'}${hours ? ` ${hours} h` : ''}` : `${hours} hour${hours === 1 ? '' : 's'}`;
    return { deadline, gap: ms <= 0 ? 'at the start' : `${gap} before the hike` };
  });

  constructor() {
    // Keep the deadline in step with the start time and the chosen option.
    this.form.controls.startTime.valueChanges.subscribe(() => this.applyCloseOption());
    this.form.controls.closeOption.valueChanges.subscribe(() => this.applyCloseOption());
  }

  private applyCloseOption(): void {
    const option = this.form.controls.closeOption.value;
    if (option === 'custom') return;
    const start = parseLocal(this.form.controls.startTime.value);
    const deadline = this.form.controls.registrationDeadline;
    if (!start) {
      deadline.setValue('');
      return;
    }
    const closes = new Date(start);
    closes.setDate(closes.getDate() - Number(option));
    deadline.setValue(toLocalInputValue(closes));
  }

  protected onTrailChange(): void {
    // A meeting point picked for the previous trail no longer makes sense.
    this.meetingPoint.set(null);
  }

  protected showError(name: string): boolean {
    const control = this.form.get(name);
    return !!control && control.invalid && (control.touched || this.submitted());
  }

  protected serverFieldError(name: string): string | null {
    return this.serverFieldErrors()[name] ?? null;
  }

  protected submit(): void {
    this.submitted.set(true);
    this.serverError.set(null);
    this.serverFieldErrors.set({});
    if (this.form.invalid || this.outOfSeason() || this.totalMinutes() < 15) {
      this.focusFirstInvalid();
      return;
    }

    const v = this.form.getRawValue();
    const request: CreateHikeRequest = {
      trailId: v.trailId,
      title: v.title.trim(),
      description: v.description.trim(),
      startTime: v.startTime,
      expectedDurationMinutes: this.totalMinutes(),
      registrationDeadline: v.registrationDeadline,
      capacity: v.capacity,
      meetingPoint: this.meetingPoint(),
    };

    this.submitting.set(true);
    this.hikes.create(request).subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigate(['/hikes/organized'], { state: { flash: `"${request.title}" was created and is open for sign-ups.` } });
      },
      error: (err) => {
        this.submitting.set(false);
        const readable = readError(err);
        this.serverFieldErrors.set(readable.fieldErrors);
        this.serverError.set(readable.message);
        window.scrollTo({ top: 0, behavior: 'smooth' });
      },
    });
  }

  private focusFirstInvalid(): void {
    queueMicrotask(() => document.querySelector<HTMLElement>('form .ng-invalid:not(form), .field--invalid input')?.focus());
  }
}

function toLocalInputValue(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
