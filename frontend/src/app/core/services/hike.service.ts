import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateHikeRequest, HikeSummary } from '../models/hike.models';

/** Create Hike and Cancel Hike endpoints (Person 3). Browse and sign-up calls belong in Person 4's service. */
@Injectable({ providedIn: 'root' })
export class HikeService {
  private readonly http = inject(HttpClient);

  create(request: CreateHikeRequest): Observable<{ hikeId: string }> {
    return this.http.post<{ hikeId: string }>('/api/hikes', request);
  }

  organized(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/hikes/organized');
  }

  all(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/admin/hikes');
  }

  cancel(hikeId: string, reason: string): Observable<HikeSummary> {
    return this.http.post<HikeSummary>(`/api/hikes/${hikeId}/cancel`, { reason });
  }
}
