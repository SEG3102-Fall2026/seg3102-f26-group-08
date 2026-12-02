import {
  ChangeDetectionStrategy,
  Component,
  inject,
  signal,
} from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { HikerProfile, HikerProfileService } from '../../core/services/hiker-profile.service';
import { SkillLevel } from '../../core/services/registration.service';
import { readError } from '../../core/api/api-error';

@Component({
  selector: 'app-profile',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss',
})
export class ProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly profileApi = inject(HikerProfileService);

  protected readonly profile = signal<HikerProfile | null>(null);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected readonly skillLevels: SkillLevel[] = [
    'BEGINNER',
    'INTERMEDIATE',
    'ADVANCED',
    'EXPERT',
  ];

  protected readonly form = this.fb.nonNullable.group({
    names: ['', [Validators.required, Validators.maxLength(120)]],
    phone: ['', Validators.required],
    homeAddress: ['', Validators.required],
    emergencyContactName: ['', Validators.required],
    emergencyContactPhone: ['', Validators.required],
    skillLevel: ['BEGINNER' as SkillLevel, Validators.required],
  });

  constructor() {
    this.loadProfile();
  }

  protected loadProfile(): void {
    this.loading.set(true);
    this.error.set(null);

    this.profileApi.getMyProfile().subscribe({
      next: (profile) => {
        this.profile.set(profile);
        this.form.patchValue({
          names: profile.names,
          phone: profile.phone,
          homeAddress: profile.homeAddress,
          emergencyContactName: profile.emergencyContactName,
          emergencyContactPhone: profile.emergencyContactPhone,
          skillLevel: profile.skillLevel,
        });
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(readError(err).message);
        this.loading.set(false);
      },
    });
  }

  protected saveProfile(): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    this.success.set(null);

    this.profileApi.updateMyProfile(this.form.getRawValue()).subscribe({
      next: (updated) => {
        this.profile.set(updated);
        this.success.set('Your profile was updated successfully.');
        this.saving.set(false);
      },
      error: (err) => {
        this.error.set(readError(err).message);
        this.saving.set(false);
      },
    });
  }
}
