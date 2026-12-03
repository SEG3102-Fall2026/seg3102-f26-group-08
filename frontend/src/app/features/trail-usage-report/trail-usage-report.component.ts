import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Trail } from '../../core/models/hike.models';
import { TrailService } from '../../core/services/trail.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { TrailMapComponent } from '../../shared/map/trail-map.component';

interface TrailOption { id: string; name: string; }
interface TrailUsageReport {
  trailId: string; trailName: string; startDate: string; endDate: string;
  totalHikes: number; cancelledHikes: number; confirmedParticipants: number;
}

@Component({
  selector: 'app-trail-usage-report',
  standalone: true,
  imports: [FormsModule, PageHeaderComponent, TrailMapComponent],
  templateUrl: './trail-usage-report.component.html',
  styleUrls: ['./trail-usage-report.component.css']
})
export class TrailUsageReportComponent implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly trailService = inject(TrailService);
  private readonly endpoint = '/api/admin/reports/trail-usage';
  readonly trails = signal<TrailOption[]>([]);
  readonly selectedTrail = signal<Trail | null>(null);
  readonly mapError = signal(false);
  readonly report = signal<TrailUsageReport | null>(null);
  readonly loadingTrails = signal(true);
  readonly loading = signal(false);
  readonly error = signal('');
  trailId = '';
  startDate = '';
  endDate = '';

  ngOnInit(): void {
    this.http.get<TrailOption[]>(`${this.endpoint}/trails`).subscribe({
      next: trails => { this.trails.set(trails); this.loadingTrails.set(false); },
      error: err => { this.error.set(this.message(err)); this.loadingTrails.set(false); }
    });
  }

  chooseTrail(id: string): void {
    this.trailId = id;
    this.report.set(null);
    this.selectedTrail.set(null);
    this.mapError.set(false);
    if (!id) return;
    this.trailService.trail(id).subscribe({
      next: trail => { if (this.trailId === id) this.selectedTrail.set(trail); },
      error: () => { if (this.trailId === id) this.mapError.set(true); }
    });
  }

  generate(): void {
    this.error.set('');
    this.report.set(null);
    if (!this.trailId || !this.startDate || !this.endDate || this.endDate < this.startDate) {
      this.error.set('Select a trail and a valid date range.');
      return;
    }
    this.loading.set(true);
    const params = new HttpParams().set('trailId', this.trailId)
      .set('startDate', this.startDate).set('endDate', this.endDate);
    this.http.get<TrailUsageReport>(this.endpoint, { params }).subscribe({
      next: report => { this.report.set(report); this.loading.set(false); },
      error: err => { this.error.set(this.message(err)); this.loading.set(false); }
    });
  }

  private message(err: HttpErrorResponse): string {
    if (err.status === 401) return 'Sign in to view the report.';
    if (err.status === 403) return 'Only administrators can view the report.';
    if (err.status === 400) return 'The selected trail or date range is invalid.';
    return 'Could not load the report. Please try again.';
  }
}
