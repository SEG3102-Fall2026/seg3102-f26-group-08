package seg3102.hikingapp.application.services

import java.util.UUID

/**
 * External email service for sign-up results, outside the domain. Stubbed in the test sources until deliverable 3.
 * A failure is reported by throwing; the application layer logs it and keeps the domain change.
 */
interface SignUpEmailService {
    /** Tells [hikerId] that their sign-up for [hikeId] is confirmed. */
    fun sendSignUpConfirmation(hikerId: UUID, hikeId: UUID)

    /** Tells [hikerId] that they are waitlisted for [hikeId] at [position]. */
    fun sendWaitlistPosition(hikerId: UUID, hikeId: UUID, position: Int)

    /** Tells [hikerId] that their waitlisted sign-up for [hikeId] was promoted to confirmed. */
    fun sendPromotion(hikerId: UUID, hikeId: UUID)

    /** Tells [hikerId] that [hikeId] was cancelled by its organizer or an administrator, with the [reason]. */
    fun sendHikeCancellation(hikerId: UUID, hikeId: UUID, reason: String)
}
