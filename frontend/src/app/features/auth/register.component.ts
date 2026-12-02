import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { readError } from '../../core/api/api-error';
import { RegistrationService, SkillLevel } from '../../core/services/registration.service';
import { AlertComponent } from '../../shared/components/alert.component';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { toSignal } from '@angular/core/rxjs-interop';
import { startWith } from 'rxjs';

@Component({
  selector: 'app-register',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, PageHeaderComponent, AlertComponent],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss',
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly registration = inject(RegistrationService);
  private readonly router = inject(Router);

  protected readonly skillLevels: SkillLevel[] = [
    'BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT',
  ];

  protected readonly form = this.fb.nonNullable.group({
    invitationCode: ['', [Validators.required, Validators.pattern(/\S/)]],
    names: ['', [Validators.required, Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    phone: ['', [Validators.required, Validators.pattern(/\S/)]],
    homeAddress: ['', [Validators.required, Validators.pattern(/\S/)]],
    dateOfBirth: ['', Validators.required],
    emergencyContactName: ['', [Validators.required, Validators.pattern(/\S/)]],
    emergencyContactPhone: ['', [Validators.required, Validators.pattern(/\S/)]],
    skillLevel: ['BEGINNER' as SkillLevel, Validators.required],
    waiverAccepted: [false, Validators.requiredTrue],
    guardianName: [''],
    guardianWaiverAccepted: [false],
  });

  protected readonly submitted = signal(false);
  protected readonly submitting = signal(false);
  protected readonly serverError = signal<string | null>(null);
  protected readonly serverFieldErrors = signal<Record<string, string>>({});
  private readonly dateOfBirth = toSignal(
    this.form.controls.dateOfBirth.valueChanges.pipe(
      startWith(this.form.controls.dateOfBirth.value)
    ),
    { initialValue: this.form.controls.dateOfBirth.value }
  );

  protected readonly isMinor = computed(() => {
    const dob = this.dateOfBirth();
    if (!dob) return false;

    const birth = new Date(`${dob}T00:00:00`);
    const today = new Date();

    const eighteenthBirthday = new Date(birth);
    eighteenthBirthday.setFullYear(eighteenthBirthday.getFullYear() + 18);

    return eighteenthBirthday > today;
  });

  constructor() {
    this.form.controls.dateOfBirth.valueChanges.subscribe(() => {
      this.updateGuardianValidation();
    });
  }

  private updateGuardianValidation(): void {
    const name = this.form.controls.guardianName;
    const waiver = this.form.controls.guardianWaiverAccepted;

    if (this.isMinor()) {
      name.setValidators([Validators.required, Validators.pattern(/\S/)]);
      waiver.setValidators([Validators.requiredTrue]);
    } else {
      name.clearValidators();
      waiver.clearValidators();
      name.setValue('');
      waiver.setValue(false);
    }

    name.updateValueAndValidity();
    waiver.updateValueAndValidity();
  }

  protected showError(name: string): boolean {
    const control = this.form.get(name);
    return !!control && control.invalid && (control.touched || this.submitted());
  }

  protected submit(): void {
    this.submitted.set(true);
    this.serverError.set(null);
    this.serverFieldErrors.set({});

    this.updateGuardianValidation();

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();

    this.submitting.set(true);

    this.registration.register({
      ...value,
      invitationCode: value.invitationCode.trim(),
      names: value.names.trim(),
      email: value.email.trim(),
      phone: value.phone.trim(),
      homeAddress: value.homeAddress.trim(),
      emergencyContactName: value.emergencyContactName.trim(),
      emergencyContactPhone: value.emergencyContactPhone.trim(),
      guardianName: this.isMinor() ? value.guardianName.trim() : null,
      guardianWaiverAccepted: this.isMinor() ? value.guardianWaiverAccepted : null,
    }).subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigate(['/login'], {
          state: { flash: 'Registration successful! You can now sign in.' },
        });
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
}
