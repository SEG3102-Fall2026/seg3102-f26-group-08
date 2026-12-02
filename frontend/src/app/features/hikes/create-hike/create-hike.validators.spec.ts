import { FormControl, FormGroup } from '@angular/forms';
import { deadlineWindowValidator, futureValidator, seasonAllows } from './create-hike.validators';

describe('Create Hike validators', () => {
  const group = (start: string, deadline: string) =>
    new FormGroup({ startTime: new FormControl(start), registrationDeadline: new FormControl(deadline) });

  it('accepts a deadline within 14 days before the start', () => {
    expect(deadlineWindowValidator(group('2026-11-10T09:00', '2026-10-27T09:00'))).toBeNull();
  });

  it('rejects a deadline after the start', () => {
    expect(deadlineWindowValidator(group('2026-11-10T09:00', '2026-11-10T10:00'))).toEqual({ deadlineAfterStart: true });
  });

  it('rejects a deadline more than 14 days before the start', () => {
    expect(deadlineWindowValidator(group('2026-11-10T09:00', '2026-10-20T09:00'))).toEqual({ deadlineTooEarly: true });
  });

  it('rejects a start in the past', () => {
    const now = () => new Date('2026-10-10T12:00');
    expect(futureValidator(now)(new FormControl('2026-10-09T12:00'))).toEqual({ past: true });
    expect(futureValidator(now)(new FormControl('2026-10-11T12:00'))).toBeNull();
  });

  it('uses the same seasons as the backend (summer is May to October)', () => {
    expect(seasonAllows('SUMMER_ONLY', new Date('2026-07-01T09:00'))).toBe(true);
    expect(seasonAllows('SUMMER_ONLY', new Date('2026-12-10T09:00'))).toBe(false);
    expect(seasonAllows('WINTER_ONLY', new Date('2026-12-10T09:00'))).toBe(true);
    expect(seasonAllows('YEAR_ROUND', new Date('2026-12-10T09:00'))).toBe(true);
  });
});
