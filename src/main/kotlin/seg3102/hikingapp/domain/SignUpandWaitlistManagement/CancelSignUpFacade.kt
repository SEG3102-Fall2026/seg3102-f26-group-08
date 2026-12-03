package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

/** Result of a successful cancellation: the cancelled sign-up and the waitlisted sign-up promoted in its place, if any. */
data class SignUpCancellation(val cancelled: SignUp, val promoted: SignUp?)

class CancelSignUpFacade(
    private val signUps: SignUpRepository,
    private val hikers: HikerFacade,
    private val hikes: HikeFacade,
    private val clock: Clock
) {

    fun cancelSignUp(
        actor: AuthenticatedActor,
        signUpId: UUID
    ): SignUpCancellation {
        val hiker = hikers.hikerFor(actor) ?: throw SignUpRejectedException(SignUpRejection.HIKER_REQUIRED)
        val signUp = signUps.findById(signUpId) ?: throw SignUpRejectedException(SignUpRejection.SIGN_UP_NOT_FOUND)
        // Do not disclose another hiker's registration, even when its ID is known.
        if (signUp.hikerId != hiker.id) throw SignUpRejectedException(SignUpRejection.SIGN_UP_NOT_FOUND)
        val hike = hikes.findById(signUp.hikeId) ?: throw SignUpRejectedException(SignUpRejection.HIKE_NOT_FOUND)
        signUp.cancellationRejection(hike, ZonedDateTime.now(clock))?.let { throw SignUpRejectedException(it) }

        val wasConfirmed = signUp.status == SignUpStatus.CONFIRMED

        // Cancel the sign-up.
        signUp.cancel()
        signUps.save(signUp)

        // Retrieve the remaining waitlisted participants in FIFO order.
        val waitlisted = signUps.findByHikeId(hike.id)
            .filter { it.status == SignUpStatus.WAITLISTED }
            .sortedBy { it.waitlistPosition?.position ?: Int.MAX_VALUE }

        // A waitlisted cancellation does not free a confirmed place: close the gap in the waitlist.
        if (!wasConfirmed) {
            waitlisted.forEachIndexed { index, remaining ->
                remaining.updateWaitlistPosition(index + 1)
                signUps.save(remaining)
            }
            return SignUpCancellation(signUp, null)
        }

        var promotedSignUp: SignUp? = null

        if (waitlisted.isNotEmpty()) {

            // Promote the first person on the waitlist.
            val promoted = waitlisted.first()
            promoted.confirm()
            signUps.save(promoted)
            promotedSignUp = promoted

            // Update the remaining waitlist positions.
            waitlisted.drop(1).forEachIndexed { index, remaining ->
                remaining.updateWaitlistPosition(index + 1)
                signUps.save(remaining)
            }

        } else if (hike.status == HikeStatus.FULL) {

            // Reopen the hike if there is no one to promote.
            hikes.reopen(hike.id, actor.subject)
        }

        return SignUpCancellation(signUp, promotedSignUp)
    }
}