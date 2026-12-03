import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SkillLevel } from './registration.service';

export interface AdminHiker {
  id: string;
  names: string;
  email: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: SkillLevel;
  membershipStatus: string;
  isOrganizer: boolean;
  organizerLevel: SkillLevel | null;
}

export interface UpdateMembershipRequest {
  hikerId: string;
  membershipStatus: string;
}

export interface RecordCertificationRequest {
  hikerId: string;
  certificateNumber: string;
  issueDate: string;
  expiryDate: string;
  organizerLevel: SkillLevel;
}

@Injectable({ providedIn: 'root' })
export class AdminHikersService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = '/api/admin/hikers';

  getAllHikers(): Observable<AdminHiker[]> {
    return this.http.get<AdminHiker[]>(this.endpoint, {
      withCredentials: true
    });
  }

  updateMembership(
    request: UpdateMembershipRequest
  ): Observable<AdminHiker> {
    return this.http.put<AdminHiker>(
      `${this.endpoint}/membership-status`,
      request,
      { withCredentials: true }
    );
  }

  recordCertification(
    request: RecordCertificationRequest
  ): Observable<AdminHiker> {
    return this.http.post<AdminHiker>(
      `${this.endpoint}/certification`,
      request,
      { withCredentials: true }
    );
  }
}
