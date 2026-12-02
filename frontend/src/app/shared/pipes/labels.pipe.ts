import { Pipe, PipeTransform } from '@angular/core';

const DIFFICULTY: Record<string, string> = {
  BEGINNER: 'Beginner',
  INTERMEDIATE: 'Intermediate',
  ADVANCED: 'Advanced',
  EXPERT: 'Expert',
};

const SEASON: Record<string, string> = {
  YEAR_ROUND: 'Open year-round',
  SUMMER_ONLY: 'Summer only (May 1 to Oct 31)',
  WINTER_ONLY: 'Winter only (Nov 1 to Apr 30)',
};

/** BEGINNER -> Beginner. */
@Pipe({ name: 'difficulty' })
export class DifficultyPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return value ? (DIFFICULTY[value] ?? value) : 'Unknown';
  }
}

/** SUMMER_ONLY -> Summer only (May 1 to Oct 31). */
@Pipe({ name: 'season' })
export class SeasonPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return value ? (SEASON[value] ?? value) : '';
  }
}

/** 150 -> 2 h 30 min. */
@Pipe({ name: 'duration' })
export class DurationPipe implements PipeTransform {
  transform(minutes: number | null | undefined): string {
    if (minutes == null) return '';
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    if (h === 0) return `${m} min`;
    return m === 0 ? `${h} h` : `${h} h ${m} min`;
  }
}
