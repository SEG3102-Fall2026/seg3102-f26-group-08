import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BrowseHike, SkillLevel } from '../models/hike.models';

@Injectable({ providedIn: 'root' })
export class BrowseHikesService {
  private readonly http = inject(HttpClient);

  details(hikeId: string): Observable<BrowseHike> {
    return this.http.get<BrowseHike>(`/api/hikes/${encodeURIComponent(hikeId)}`);
  }

  browse(filters: { trailName?: string; startDate?: string; difficulty?: SkillLevel } = {}): Observable<BrowseHike[]> {
    let params = new HttpParams();
    const trailName = filters.trailName?.trim();
    if (trailName) params = params.set('trailName', trailName);
    if (filters.startDate) params = params.set('startDate', filters.startDate);
    if (filters.difficulty) params = params.set('difficulty', filters.difficulty);
    return this.http.get<BrowseHike[]>('/api/hikes', { params });
  }
}
