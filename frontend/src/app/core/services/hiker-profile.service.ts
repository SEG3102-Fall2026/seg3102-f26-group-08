import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SkillLevel } from './registration.service';

export interface HikerProfile {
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

export interface UpdateHikerProfileRequest {
  names: string;
  phone: string;
  homeAddress: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: SkillLevel;
}

@Injectable({ providedIn: 'root' })
export class HikerProfileService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = '/api/hikers/me';

  getMyProfile(): Observable<HikerProfile> {
    return this.http.get<HikerProfile>(this.endpoint, {
      withCredentials: true,
    });
  }

  updateMyProfile(
    request: UpdateHikerProfileRequest
  ): Observable<HikerProfile> {
    return this.http.put<HikerProfile>(this.endpoint, request, {
      withCredentials: true,
    });
  }
}
