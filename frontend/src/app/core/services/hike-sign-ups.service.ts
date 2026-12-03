import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { HikeSignUpResult } from '../models/hike.models';

@Injectable({ providedIn: 'root' })
export class HikeSignUpsService {
  private readonly http = inject(HttpClient);

  register(hikeId: string): Observable<HikeSignUpResult> {
    return this.http.post<HikeSignUpResult>(`/api/hikes/${encodeURIComponent(hikeId)}/sign-ups`, {});
  }
}
