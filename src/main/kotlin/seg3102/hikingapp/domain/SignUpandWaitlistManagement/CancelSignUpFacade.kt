package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class CancelSignUpFacade(
    private val signUps: SignUpRepository,
    private val hikers: HikerFacade,
    private val hikes: HikeFacade,
    private val clock: Clock
) {

    fun cancelSignUp(
        actor: AuthenticatedActor,
        signUpId: UUID
    ): Boolean {

        // Resolve the authenticated hiker.
        val hiker = hikers.hikerFor(actor) ?: return false

        // Find the sign-up.
        val signUp = signUps.findById(signUpId) ?: return false

        // A hiker can only cancel their own sign-up.
        if (signUp.hikerId != hiker.id) return false

        // Reject an already-cancelled sign-up.
        if (signUp.status == SignUpStatus.CANCELLED) return false

        // Retrieve the hike.
        val hike = hikes.findById(signUp.hikeId) ?: return false

        // Reject hikes that are closed or cancelled.
        if (hike.status == HikeStatus.CLOSED ||
            hike.status == HikeStatus.CANCELLED
        ) return false

        // Check the registration deadline.
        val now = ZonedDateTime.now(clock)
            .withZoneSameInstant(hike.startTime.zone)

        if (!now.isBefore(hike.registrationDeadline)) return false

        val wasConfirmed = signUp.status == SignUpStatus.CONFIRMED

        // Cancel the sign-up.
        signUp.cancel()
        signUps.save(signUp)

        // A waitlisted cancellation does not require promotion.
        if (!wasConfirmed) {
            return true
        }

        // Retrieve the remaining waitlisted participants in FIFO order.
        val waitlisted = signUps.findByHikeId(hike.id)
            .filter { it.status == SignUpStatus.WAITLISTED }
            .sortedBy { it.waitlistPosition?.position ?: Int.MAX_VALUE }

        if (waitlisted.isNotEmpty()) {

            // Promote the first person on the waitlist.
            val promoted = waitlisted.first()
            promoted.confirm()
            signUps.save(promoted)

            // Update the remaining waitlist positions.
            waitlisted.drop(1).forEachIndexed { index, remaining ->
                remaining.updateWaitlistPosition(index + 1)
                signUps.save(remaining)
            }

        } else if (hike.status == HikeStatus.FULL) {

            // Reopen the hike if there is no one to promote.
            hikes.reopen(hike.id, actor.subject)
        }

        return true
    }
}