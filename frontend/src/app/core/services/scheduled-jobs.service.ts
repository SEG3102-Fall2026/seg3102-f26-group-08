import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

/** Response of the manual triggers (JobResult in AdminJobsController.kt). */
export interface JobResult {
  hikeId: string;
  action: 'CLOSE_HIKE' | 'SEND_REMINDER';
  performed: boolean;
  message: string;
}

/** Manual Close Hike and Send Hike Reminder triggers (Person 5). Administrators only. */
@Injectable({ providedIn: 'root' })
export class ScheduledJobsService {
  private readonly http = inject(HttpClient);

  closeHike(hikeId: string): Observable<JobResult> {
    return this.http.post<JobResult>(`/api/admin/jobs/close-hike/${hikeId}`, {});
  }

  sendReminder(hikeId: string): Observable<JobResult> {
    return this.http.post<JobResult>(`/api/admin/jobs/send-reminder/${hikeId}`, {});
  }
}
