
package seg3102.hikingapp.stubs

import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.util.UUID

/**
 * In-memory repository used by the Sign-Up and Cancel Sign-Up contracts.
 */
class InMemorySignUpRepository : SignUpRepository {

    val records: MutableMap<UUID, SignUp> = linkedMapOf()

    override fun findById(id: UUID): SignUp? =
        records[id]

    override fun findByHikeId(hikeId: UUID): List<SignUp> =
        records.values.filter { it.hikeId == hikeId }

    override fun findByHikerId(hikerId: UUID): List<SignUp> =
        records.values.filter { it.hikerId == hikerId }

    override fun findActiveByHikerAndHike(
        hikerId: UUID,
        hikeId: UUID
    ): SignUp? =
        records.values.firstOrNull {
            it.hikerId == hikerId &&
                    it.hikeId == hikeId &&
                    it.status != SignUpStatus.CANCELLED
        }

    override fun save(signUp: SignUp) {
        records[signUp.id] = signUp
    }
}

/**
 * Records every sign-up email attempt. When failNextAttempt is set, the next attempt is recorded and then throws,
 * like an unreachable mail server.
 */
class RecordingSignUpEmailService : seg3102.hikingapp.application.services.SignUpEmailService {
    data class Attempt(val kind: String, val hikerId: UUID, val hikeId: UUID, val position: Int? = null)

    val attempts: MutableList<Attempt> = mutableListOf()
    var failNextAttempt = false

    override fun sendSignUpConfirmation(hikerId: UUID, hikeId: UUID) = record(Attempt(CONFIRMATION, hikerId, hikeId))

    override fun sendWaitlistPosition(hikerId: UUID, hikeId: UUID, position: Int) =
        record(Attempt(WAITLIST_POSITION, hikerId, hikeId, position))

    override fun sendPromotion(hikerId: UUID, hikeId: UUID) = record(Attempt(PROMOTION, hikerId, hikeId))

    override fun sendHikeCancellation(hikerId: UUID, hikeId: UUID, reason: String) =
        record(Attempt(HIKE_CANCELLATION, hikerId, hikeId))

    fun promotions(): List<Attempt> = attempts.filter { it.kind == PROMOTION }

    private fun record(attempt: Attempt) {
        attempts.add(attempt)
        if (failNextAttempt) {
            failNextAttempt = false
            throw IllegalStateException("Injected email failure")
        }
    }

    companion object {
        const val CONFIRMATION = "confirmation"
        const val WAITLIST_POSITION = "waitlist position"
        const val PROMOTION = "promotion"
        const val HIKE_CANCELLATION = "hike cancellation"
    }
}
