import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { Trail } from '../models/hike.models';

/** Trails for the Create Hike picker and every map. Responses are cached, since trail data rarely changes. */
@Injectable({ providedIn: 'root' })
export class TrailService {
  private readonly http = inject(HttpClient);
  private permitted$?: Observable<Trail[]>;
  private readonly byId = new Map<string, Observable<Trail>>();

  permittedTrails(): Observable<Trail[]> {
    this.permitted$ ??= this.http.get<Trail[]>('/api/trails').pipe(shareReplay({ bufferSize: 1, refCount: false }));
    return this.permitted$;
  }

  trail(trailId: string): Observable<Trail> {
    let cached = this.byId.get(trailId);
    if (!cached) {
      cached = this.http.get<Trail>(`/api/trails/${trailId}`).pipe(shareReplay({ bufferSize: 1, refCount: false }));
      this.byId.set(trailId, cached);
    }
    return cached;
  }
}
