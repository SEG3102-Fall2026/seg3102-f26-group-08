package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingRepository
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.EligibilityPolicy
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class SignUpFacade(
    private val signUps: SignUpRepository,
    private val hikers: HikerFacade,
    private val hikes: HikeFacade,
    private val listings: HikeListingRepository,
    private val eligibility: EligibilityPolicy,
    private val clock: Clock
) {

    fun signUpForHike(
        actor: AuthenticatedActor,
        signUpInfo: SignUpForHikeDto
    ): UUID? {

        // Identify the authenticated hiker.
        val hiker = hikers.hikerFor(actor) ?: return null

        // Only active members can sign up.
        if (!hiker.isActiveMember()) return null

        // Retrieve the hike.
        val hike = hikes.findById(signUpInfo.hikeId) ?: return null

        // The organizer of the selected hike cannot take a participant place in it.
        if (hike.organizerId == hiker.id) return null

        // Only open or full hikes can accept registrations.
        if (hike.status != HikeStatus.OPEN &&
            hike.status != HikeStatus.FULL
        ) return null

        // Registration closes at the deadline.
        val now = ZonedDateTime.now(clock)
            .withZoneSameInstant(hike.startTime.zone)

        if (!now.isBefore(hike.registrationDeadline)) return null

        // Retrieve the hike listing to check its difficulty.
        val listing = listings.findAll()
            .find { it.hikeId == hike.id } ?: return null

        // Check the hiker's skill level against the hike difficulty.
        if (!eligibility.isEligible(hiker.skillLevel, listing.difficulty)) {
            return null
        }

        // Prevent duplicate active registrations.
        if (signUps.findActiveByHikerAndHike(hiker.id, hike.id) != null) {
            return null
        }

        // Create the sign-up.
        val signUpId = UUID.randomUUID()

        val confirmedCount = signUps.countConfirmedByHikeId(hike.id)

        val signUp = if (confirmedCount < hike.capacity) {

            SignUp(
                id = signUpId,
                hikeId = hike.id,
                hikerId = hiker.id,
                signedUpAt = now,
                initialStatus = SignUpStatus.CONFIRMED
            )

        } else {

            val waitlistedCount = signUps.findByHikeId(hike.id)
                .count { it.status == SignUpStatus.WAITLISTED }

            SignUp(
                id = signUpId,
                hikeId = hike.id,
                hikerId = hiker.id,
                signedUpAt = now,
                initialStatus = SignUpStatus.WAITLISTED,
                initialWaitlistPosition = WaitlistPosition(waitlistedCount + 1)
            )
        }

        // Save the sign-up.
        signUps.save(signUp)

        // Mark the hike as full when its capacity is reached.
        if (signUp.status == SignUpStatus.CONFIRMED &&
            confirmedCount + 1 >= hike.capacity
        ) {
            hikes.markFull(hike.id, actor.subject)
        }

        return signUpId
    }

    /** Lets the application layer read the saved sign-up (status and waitlist position) for the result email. */
    fun findSignUp(signUpId: UUID): SignUp? = signUps.findById(signUpId)
}