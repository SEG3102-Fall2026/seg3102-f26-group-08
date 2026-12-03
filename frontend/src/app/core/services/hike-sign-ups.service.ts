import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { HikeSignUpResult, MySignUp } from '../models/hike.models';

@Injectable({ providedIn: 'root' })
export class HikeSignUpsService {
  private readonly http = inject(HttpClient);

  mine(): Observable<MySignUp[]> {
    return this.http.get<MySignUp[]>('/api/hikers/me/sign-ups');
  }

  register(hikeId: string): Observable<HikeSignUpResult> {
    return this.http.post<HikeSignUpResult>(`/api/hikes/${encodeURIComponent(hikeId)}/sign-ups`, {});
  }
}
