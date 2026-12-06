package seg3102.hikingapp.application.dtos.queries

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class CreateHikeDto(
    val title: String,
    val description: String,
    val trailId: UUID,
    val startTime: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    /** Bonus: hiking map. Optional; when absent the trail's starting point is the meeting point. */
    val meetingPoint: MeetingPointDto? = null
)

data class MeetingPointDto(val latitude: Double, val longitude: Double)

data class CancelHikeDto(
    val hikeId: UUID,
    val reason: String
)

data class CloseHikeDto(val hikeId: UUID)

/**
 * [manual] is true when an administrator triggers the reminder by hand (the scheduler leaves it false).
 * A manual reminder skips the "exactly 24 hours before the start" timing rule; see NotificationFacade.
 */
data class SendHikeReminderDto(val hikeId: UUID, val manual: Boolean = false)

data class BrowseHikesDto(
    val trailName: String? = null,
    val startDate: LocalDate? = null,
    val difficulty: SkillLevel? = null,
    val actor: AuthenticatedActor? = null
)

data class BrowseHikeResultDto(
    val hikeId: UUID,
    val title: String,
    val description: String,
    val trailName: String,
    val difficulty: SkillLevel,
    val startTime: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val startingPoint: String,
    val organizerName: String,
    val remainingSpots: Int,
    val eligible: Boolean,
    val trailId: UUID,
    val meetingPoint: MeetingPointDto?,
    val capacity: Int,
    val status: String
)
