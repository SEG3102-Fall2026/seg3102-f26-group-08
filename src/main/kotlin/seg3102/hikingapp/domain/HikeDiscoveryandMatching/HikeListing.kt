package seg3102.hikingapp.domain.HikeDiscoveryandMatching

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikeManagement.MeetingPoint
import java.time.LocalDateTime
import java.util.UUID

/** Status of a hike as seen by Hike Discovery (its own copy, independent of Hike Management's model). */
enum class HikeListingStatus { OPEN, FULL, CLOSED, CANCELLED, COMPLETED }

/**
 * Read model of a hike for discovery. hikeId is an id reference to Hike (Hike Management).
 * TEAM NOTE: how a listing is kept in sync with Hike Management and Sign-Up is left to deliverable 3.
 */
data class HikeListing(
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
    val capacity: Int,
    val confirmedParticipants: Int,
    val status: HikeListingStatus,
    val trailId: UUID,
    val meetingPoint: MeetingPoint? = null
) {
    fun remainingSpots(): Int = maxOf(0, capacity - confirmedParticipants)

    /** D1 assumption 15: upcoming open and full hikes are browsable. */
    fun isBrowsable(now: LocalDateTime): Boolean =
        (status == HikeListingStatus.OPEN || status == HikeListingStatus.FULL) && startTime.isAfter(now)
}
