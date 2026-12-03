/** Shapes returned and accepted by the backend. Keep in sync with infrastructure/web on the Kotlin side. */

export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type HikeStatus = 'OPEN' | 'FULL' | 'CLOSED' | 'CANCELLED';
export type OpenSeason = 'YEAR_ROUND' | 'SUMMER_ONLY' | 'WINTER_ONLY';

export interface Coordinates {
  latitude: number;
  longitude: number;
}

export interface Trail {
  trailId: string;
  name: string;
  difficulty: SkillLevel;
  openSeason: OpenSeason;
  hikingPermitted: boolean;
  startingPoint: Coordinates;
  route: Coordinates[];
}

/** Public discovery response (BrowseHikeResultDto); times are local club time. */
export interface BrowseHike {
  hikeId: string;
  title: string;
  description: string;
  trailName: string;
  difficulty: SkillLevel;
  startTime: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  startingPoint: string;
  organizerName: string;
  remainingSpots: number;
  eligible: boolean;
  trailId: string;
  meetingPoint: Coordinates | null;
  capacity: number;
  status: HikeStatus;
}

export interface MySignUp {
  signUpId: string;
  hikeId: string;
  title: string;
  trailName: string;
  startTime: string;
  registrationDeadline: string;
  status: 'CONFIRMED' | 'WAITLISTED' | 'CANCELLED';
  waitlistPosition: number | null;
  hikeStatus: HikeStatus;
  detailsAvailable: boolean;
  cancellationUnavailableReason: string | null;
}

export interface HikeSignUpResult {
  signUpId: string;
  hikeId: string;
  status: 'CONFIRMED' | 'WAITLISTED';
  waitlistPosition: number | null;
}

/** Body of POST /api/hikes. Times are local club time, as typed in a datetime-local input. */
export interface CreateHikeRequest {
  trailId: string;
  title: string;
  description: string;
  startTime: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  meetingPoint: Coordinates | null;
}

export interface HikeSummary {
  hikeId: string;
  title: string;
  description: string;
  trailId: string;
  trailName: string;
  difficulty: SkillLevel | null;
  organizerName: string;
  startTime: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  status: HikeStatus;
  signUps: { confirmed: number; waitlisted: number; cancelled: number };
  meetingPoint: Coordinates | null;
  meetingPointIsTrailStart: boolean;
  cancellationReason: string | null;
  cancelledBy: string | null;
  cancellable: boolean;
}
