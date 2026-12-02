import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { OpenSeason } from '../../../core/models/hike.models';

/**
 * Client-side copies of the Create Hike rules, so the organizer sees problems before submitting.
 * The backend (HikeFacade) still decides; these only give earlier, field-level feedback.
 */

/** Parses a datetime-local value ("2026-11-10T09:00") as local time. */
export function parseLocal(value: string | null | undefined): Date | null {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

/** Same rule as OpenSeason.isOpenOn: summer is May 1 to Oct 31. */
export function seasonAllows(season: OpenSeason, date: Date): boolean {
  const summer = date.getMonth() + 1 >= 5 && date.getMonth() + 1 <= 10;
  if (season === 'SUMMER_ONLY') return summer;
  if (season === 'WINTER_ONLY') return !summer;
  return true;
}

export function futureValidator(now: () => Date = () => new Date()): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = parseLocal(control.value);
    return value && value.getTime() <= now().getTime() ? { past: true } : null;
  };
}

/**
 * Group validator on { startTime, registrationDeadline }: the deadline must be on or before the start
 * and no more than 14 days before it.
 */
export const deadlineWindowValidator: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const start = parseLocal(group.get('startTime')?.value);
  const deadline = parseLocal(group.get('registrationDeadline')?.value);
  if (!start || !deadline) return null;
  if (deadline.getTime() > start.getTime()) return { deadlineAfterStart: true };
  // Calendar days, like ZonedDateTime.minusDays(14) on the backend, so a daylight saving change does not matter.
  const earliest = new Date(start);
  earliest.setDate(earliest.getDate() - 14);
  if (deadline.getTime() < earliest.getTime()) return { deadlineTooEarly: true };
  return null;
};
