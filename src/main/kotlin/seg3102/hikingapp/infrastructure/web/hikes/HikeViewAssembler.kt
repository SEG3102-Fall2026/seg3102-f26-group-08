package seg3102.hikingapp.infrastructure.web.hikes

import org.springframework.stereotype.Component
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleAction
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.TrailCatalog.TrailCatalogFacade
import java.time.Clock
import java.time.ZonedDateTime

/** Builds the read-only view of a hike for the web layer from the Hike, its trail, its organizer and its sign-ups. */
@Component
class HikeViewAssembler(
    private val trails: TrailCatalogFacade,
    private val hikers: HikerRepository,
    private val signUps: SignUpRepository,
    private val clock: Clock
) {
    fun summary(hike: Hike): HikeSummaryResponse {
        val trail = trails.findTrail(hike.trailId)
        val statuses = signUps.findByHikeId(hike.id).groupingBy { it.status }.eachCount()
        val ownPoint = hike.meetingPoint?.let { CoordinatesResponse(it.latitude, it.longitude) }
        val trailStart = trail?.startingPoint()?.let { CoordinatesResponse(it.latitude, it.longitude) }
        val cancellation = hike.lifecycleRecords.lastOrNull { it.action == HikeLifecycleAction.CANCELLED }
        val started = !ZonedDateTime.now(clock).isBefore(hike.startTime)
        return HikeSummaryResponse(
            hikeId = hike.id,
            title = hike.title,
            description = hike.description,
            trailId = hike.trailId,
            trailName = trail?.name ?: "Unknown trail",
            difficulty = trail?.difficulty,
            organizerName = hikers.findById(hike.organizerId)?.personalInformation?.names ?: "Unknown organizer",
            startTime = hike.startTime.toOffsetDateTime(),
            expectedDurationMinutes = hike.expectedDurationMinutes,
            registrationDeadline = hike.registrationDeadline.toOffsetDateTime(),
            capacity = hike.capacity,
            status = hike.status.name,
            signUps = SignUpCountsResponse(
                confirmed = statuses[SignUpStatus.CONFIRMED] ?: 0,
                waitlisted = statuses[SignUpStatus.WAITLISTED] ?: 0,
                cancelled = statuses[SignUpStatus.CANCELLED] ?: 0
            ),
            meetingPoint = ownPoint ?: trailStart,
            meetingPointIsTrailStart = ownPoint == null,
            cancellationReason = cancellation?.reason,
            cancelledBy = cancellation?.performer,
            cancellable = hike.status != HikeStatus.CANCELLED && !started
        )
    }
}
