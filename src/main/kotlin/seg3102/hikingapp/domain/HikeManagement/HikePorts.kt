package seg3102.hikingapp.domain.HikeManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.shared.DomainEvent
import java.time.ZonedDateTime
import java.util.UUID

interface HikeRepository {
    fun findById(id: UUID): Hike?
    fun save(hike: Hike)

    /** Every hike, used by the administrator's cancel view. */
    fun findAll(): List<Hike>

    /** Hikes led by one organizer, used by "My organized hikes". */
    fun findByOrganizer(organizerId: UUID): List<Hike> = findAll().filter { it.organizerId == organizerId }
}

interface HikeFactory {
    fun create(
        info: CreateHikeDto,
        organizerId: UUID,
        startTime: ZonedDateTime,
        registrationDeadline: ZonedDateTime,
        createdAt: ZonedDateTime,
        meetingPoint: MeetingPoint? = null
    ): Hike
}

interface OrganizerResolver {
    fun resolve(actor: AuthenticatedActor): UUID?
}

interface HikerLookup {
    fun findById(id: UUID): Hiker?
}

interface TrailHikePolicy {
    fun allowsHike(trailId: UUID, date: java.time.LocalDate): Boolean
}

interface HikeEvent : DomainEvent

data class HikeCreated(
    val hikeId: UUID,
    val organizerId: UUID,
    val trailId: UUID,
    val occurredAt: ZonedDateTime
) : HikeEvent

data class HikeClosed(val hikeId: UUID, val occurredAt: ZonedDateTime) : HikeEvent

data class HikeCancelled(
    val hikeId: UUID,
    val reason: String,
    val occurredAt: ZonedDateTime
) : HikeEvent

interface HikeNotificationService {
    fun notifyCancellation(hike: Hike)
}
