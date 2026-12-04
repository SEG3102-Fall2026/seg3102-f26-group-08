package seg3102.hikingapp.infrastructure.persistence

import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.*
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.Reporting.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import java.util.UUID

// Derived read models, not a second set of records that could drift from the aggregates.
@Repository
@Transactional(readOnly = true)
class JpaHikeListingRepository(private val hikes: JpaHikeRepository, private val trails: TrailRepository,
    private val hikers: HikerRepository, private val signUps: SignUpRepository) : HikeListingRepository {
    override fun findAll(): List<HikeListing> = hikes.findAll().mapNotNull { hike ->
        val trail = trails.findById(hike.trailId) ?: return@mapNotNull null
        val organizer = hikers.findById(hike.organizerId) ?: return@mapNotNull null
        val point = trail.startingPoint()
        val confirmed = signUps.countConfirmedByHikeId(hike.id)
        val status = when (hike.status) {
            HikeStatus.OPEN -> if (confirmed >= hike.capacity) HikeListingStatus.FULL else HikeListingStatus.OPEN
            HikeStatus.FULL -> HikeListingStatus.FULL
            HikeStatus.CLOSED -> HikeListingStatus.CLOSED
            HikeStatus.CANCELLED -> HikeListingStatus.CANCELLED
        }
        HikeListing(hike.id, hike.title, hike.description, trail.name, trail.difficulty,
            hike.startTime.toLocalDateTime(), hike.expectedDurationMinutes, hike.registrationDeadline.toLocalDateTime(),
            "${hike.meetingPoint?.latitude ?: point.latitude}, ${hike.meetingPoint?.longitude ?: point.longitude}", organizer.personalInformation.names,
            hike.capacity, confirmed, status, hike.trailId, hike.meetingPoint)
    }
}

@Repository
@Transactional(readOnly = true)
class JpaTrailUsageDataSource(private val hikes: JpaHikeRepository,
    private val signUps: SignUpRepository) : TrailUsageDataSource {
    override fun hikesOnTrail(trailId: UUID, period: ReportingPeriod): List<HikeUsage> =
        hikes.findByTrailId(trailId).filter { period.contains(it.startTime.toLocalDate()) }.map {
            HikeUsage(it.id, it.status == HikeStatus.CANCELLED, signUps.countConfirmedByHikeId(it.id))
        }
}
