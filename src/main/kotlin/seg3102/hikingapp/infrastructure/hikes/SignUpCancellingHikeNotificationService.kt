package seg3102.hikingapp.infrastructure.hikes

import org.slf4j.LoggerFactory
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeNotificationService
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus

/**
 * Called by HikeFacade after a hike is saved as CANCELLED (diagram 5.10, level 2).
 * Every confirmed and waitlisted sign-up of the hike becomes CANCELLED, then each affected hiker is emailed.
 * A failed email is logged and does not undo the cancellation, the same rule as the sign-up emails.
 */
class SignUpCancellingHikeNotificationService(
    private val signUps: SignUpRepository,
    private val emails: SignUpEmailService
) : HikeNotificationService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun notifyCancellation(hike: Hike) {
        val reason = hike.lifecycleRecords.lastOrNull()?.reason.orEmpty()
        val affected = signUps.findByHikeId(hike.id).filter { it.status != SignUpStatus.CANCELLED }
        affected.forEach { signUp ->
            signUp.cancel()
            signUps.save(signUp)
        }
        affected.forEach { signUp ->
            try {
                emails.sendHikeCancellation(signUp.hikerId, hike.id, reason)
            } catch (e: Exception) {
                log.warn("Cancellation email to hiker {} for hike {} failed: {}", signUp.hikerId, hike.id, e.message)
            }
        }
    }
}
