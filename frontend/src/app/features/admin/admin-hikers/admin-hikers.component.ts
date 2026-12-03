import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AdminHikersService, AdminHiker } from '../../../core/services/admin-hikers.service';
import { readError } from '../../../core/api/api-error';
import { SkillLevel } from '../../../core/services/registration.service';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-admin-hikers',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './admin-hikers.component.html',
  styleUrl: './admin-hikers.component.scss'
})
export class AdminHikersComponent implements OnInit {
  private readonly service = inject(AdminHikersService);
  private readonly fb = inject(FormBuilder);

  readonly hikers = signal<AdminHiker[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');

  readonly membershipStatuses = ['ACTIVE', 'EXPIRED', 'SUSPENDED'];
  readonly skillLevels: SkillLevel[] = [
    'BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'
  ];

  readonly certificationForm = this.fb.group({
    hikerId: ['', Validators.required],
    certificateNumber: ['', Validators.required],
    issueDate: ['', Validators.required],
    expiryDate: ['', Validators.required],
    organizerLevel: ['BEGINNER' as SkillLevel, Validators.required]
  });

  ngOnInit(): void {
    this.loadHikers();
  }

  loadHikers(): void {
    this.loading.set(true);
    this.error.set('');

    this.service.getAllHikers().subscribe({
      next: (hikers) => {
        this.hikers.set(hikers);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(readError(err).message);
        this.loading.set(false);
      }
    });
  }

  changeMembership(hiker: AdminHiker, membershipStatus: string): void {
    this.error.set('');
    this.success.set('');

    this.service.updateMembership({
      hikerId: hiker.id,
      membershipStatus
    }).subscribe({
      next: (updated) => {
        this.hikers.update(list =>
          list.map(item => item.id === updated.id ? updated : item)
        );
        this.success.set(`Membership updated for ${updated.names}.`);
      },
      error: (err) => this.error.set(readError(err).message)
    });
  }

  recordCertification(): void {
    this.error.set('');
    this.success.set('');

    if (this.certificationForm.invalid) {
      this.certificationForm.markAllAsTouched();
      return;
    }

    const value = this.certificationForm.getRawValue();

    if (value.expiryDate! < value.issueDate!) {
      this.error.set('Expiry date cannot be before issue date.');
      return;
    }

    this.saving.set(true);

    this.service.recordCertification({
      hikerId: value.hikerId!,
      certificateNumber: value.certificateNumber!.trim(),
      issueDate: value.issueDate!,
      expiryDate: value.expiryDate!,
      organizerLevel: value.organizerLevel as SkillLevel
    }).subscribe({
      next: (updated) => {
        this.hikers.update(list =>
          list.map(item => item.id === updated.id ? updated : item)
        );
        this.success.set(`Certification recorded for ${updated.names}.`);
        this.certificationForm.reset({
          hikerId: '',
          certificateNumber: '',
          issueDate: '',
          expiryDate: '',
          organizerLevel: 'BEGINNER'
        });
        this.saving.set(false);
      },
      error: (err) => {
        this.error.set(readError(err).message);
        this.saving.set(false);
      }
    });
  }
}
