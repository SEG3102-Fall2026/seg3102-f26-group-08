import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { readError } from '../../../core/api/api-error';
import { BrowseHike, SkillLevel } from '../../../core/models/hike.models';
import { BrowseHikesService } from '../../../core/services/browse-hikes.service';
import { AlertComponent } from '../../../shared/components/alert.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { DifficultyPipe, DurationPipe } from '../../../shared/pipes/labels.pipe';

@Component({
  selector: 'app-browse-hikes',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, DatePipe, PageHeaderComponent, AlertComponent, DifficultyPipe, DurationPipe],
  templateUrl: './browse-hikes.component.html',
  styleUrl: './browse-hikes.component.scss',
})
export class BrowseHikesComponent {
  private readonly api = inject(BrowseHikesService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly hikes = signal<BrowseHike[]>([]);
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected filters: { trailName: string; startDate: string; difficulty: SkillLevel | '' } = {
    trailName: '', startDate: '', difficulty: '',
  };

  constructor() {
    this.load();
  }

  protected load(): void {
    if (this.loading()) return;
    this.loading.set(true);
    this.loadError.set(null);
    this.api.browse({ ...this.filters, difficulty: this.filters.difficulty || undefined })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (hikes) => {
          this.hikes.set(hikes);
          this.loading.set(false);
        },
        error: (error) => {
          this.loadError.set(readError(error).message);
          this.loading.set(false);
        },
      });
  }

  protected clearFilters(): void {
    if (this.loading()) return;
    this.filters = { trailName: '', startDate: '', difficulty: '' };
    this.load();
  }
}
