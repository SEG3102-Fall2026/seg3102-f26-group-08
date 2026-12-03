package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import java.time.ZonedDateTime
import java.util.UUID

class SignUp(
    val id: UUID,
    val hikeId: UUID,
    val hikerId: UUID,
    val signedUpAt: ZonedDateTime,
    initialStatus: SignUpStatus,
    initialWaitlistPosition: WaitlistPosition? = null
) {
    var status: SignUpStatus = initialStatus
        private set

    var waitlistPosition: WaitlistPosition? = initialWaitlistPosition
        private set

    init {
        require(
            (status == SignUpStatus.WAITLISTED && waitlistPosition != null) ||
                    (status != SignUpStatus.WAITLISTED && waitlistPosition == null)
        ) {
            "Only waitlisted sign-ups can have a waitlist position."
        }
    }

    fun cancellationRejection(hike: Hike, now: ZonedDateTime): SignUpRejection? = when {
        status == SignUpStatus.CANCELLED -> SignUpRejection.ALREADY_CANCELLED
        hike.status == HikeStatus.CLOSED || hike.status == HikeStatus.CANCELLED -> SignUpRejection.CANCELLATION_CLOSED
        !now.isBefore(hike.registrationDeadline) -> SignUpRejection.DEADLINE_PASSED
        else -> null
    }

    fun cancel() {
        require(status != SignUpStatus.CANCELLED) {
            "This sign-up has already been cancelled."
        }

        status = SignUpStatus.CANCELLED
        waitlistPosition = null
    }

    fun confirm() {
        require(status == SignUpStatus.WAITLISTED) {
            "Only waitlisted sign-ups can be confirmed."
        }

        status = SignUpStatus.CONFIRMED
        waitlistPosition = null
    }

    fun updateWaitlistPosition(position: Int) {
        require(status == SignUpStatus.WAITLISTED) {
            "Only waitlisted sign-ups can change their position."
        }

        waitlistPosition = WaitlistPosition(position)
    }
}