import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type SkillLevel =
  | 'BEGINNER'
  | 'INTERMEDIATE'
  | 'ADVANCED'
  | 'EXPERT';

export interface RegisterHikerRequest {
  invitationCode: string;
  names: string;
  email: string;
  password: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: SkillLevel;
  waiverAccepted: boolean;
  guardianName?: string | null;
  guardianWaiverAccepted?: boolean | null;
}

export interface RegistrationResponse {
  id: string;
  message: string;
}

@Injectable({ providedIn: 'root' })
export class RegistrationService {
  private readonly http = inject(HttpClient);

  register(request: RegisterHikerRequest): Observable<RegistrationResponse> {
    return this.http.post<RegistrationResponse>(
      '/api/hikers/register',
      request
    );
  }
}
