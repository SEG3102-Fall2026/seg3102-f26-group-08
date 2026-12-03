package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MySignUpDto
import seg3102.hikingapp.application.usecases.ListMySignUps
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejectedException
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejection
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import java.time.Clock
import java.time.ZonedDateTime

class ListMySignUpsApplication(
    private val hikers: HikerFacade,
    private val signUps: SignUpRepository,
    private val hikes: HikeRepository,
    private val trails: TrailRepository,
    private val clock: Clock
) : ListMySignUps {
    override fun listMySignUps(actor: AuthenticatedActor): List<MySignUpDto> {
        val hiker = hikers.hikerFor(actor) ?: throw SignUpRejectedException(SignUpRejection.HIKER_REQUIRED)
        val now = ZonedDateTime.now(clock)
        return signUps.findByHikerId(hiker.id).map { signUp ->
            val hike = checkNotNull(hikes.findById(signUp.hikeId)) { "A saved registration refers to a missing hike." }
            MySignUpDto(
                signUpId = signUp.id,
                hikeId = hike.id,
                title = hike.title,
                trailName = trails.findById(hike.trailId)?.name ?: "Unknown trail",
                startTime = hike.startTime.toOffsetDateTime(),
                registrationDeadline = hike.registrationDeadline.toOffsetDateTime(),
                status = signUp.status.name,
                waitlistPosition = signUp.waitlistPosition?.position,
                hikeStatus = hike.status.name,
                detailsAvailable = hike.startTime.isAfter(now) &&
                    (hike.status == HikeStatus.OPEN || hike.status == HikeStatus.FULL),
                cancellationUnavailableReason = signUp.cancellationRejection(hike, now)?.message
            )
        }.sortedBy { it.startTime.toInstant() }
    }
}
